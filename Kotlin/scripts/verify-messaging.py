#!/usr/bin/env python3
"""Verify Kotlin messaging examples on their complete module paths and both generated images.

Owns only the disposable containers it creates. Never skips missing Docker or failed checks.
"""
import argparse
import datetime
import json
import os
from pathlib import Path
import re
import shutil
import socket
import subprocess
import time

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--moditect-directory', default='jlink-image')
parser.add_argument('--examples', nargs='+', choices=['mailclient', 'kafka', 'rabbitmq', 'websockets'],
                    default=['mailclient', 'kafka', 'rabbitmq', 'websockets'])
parser.add_argument('--mailpit-image', default='axllent/mailpit:v1.33.1')
parser.add_argument('--kafka-image', default='apache/kafka:4.2.2')
parser.add_argument('--rabbitmq-image', default='rabbitmq:4-management@sha256:753099a19b577c322117f793f864b3129cbba96d40317221a69d73976e3c843c')
args = parser.parse_args()
java, docker = shutil.which('java'), shutil.which('docker')
if not java or (not docker and any(x != 'websockets' for x in args.examples)):
    raise SystemExit('JDK 25+ and Docker are required')
stamp = datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d-%H%M%S-%f')
output = root / 'target' / ('messaging-verification-' + stamp)
output.mkdir(parents=True)
results = []
containers = []
env = os.environ.copy()


def command(command, timeout=90):
    return subprocess.run(command, cwd=root, env=env, capture_output=True, text=True, errors='replace', timeout=timeout)


def run(name, cmd, marker=None, timeout=120):
    print(name, flush=True)
    result = command(cmd, timeout)
    log = result.stdout + result.stderr
    (output / (name + '.log')).write_text(log, encoding='utf-8')
    passed = result.returncode == 0 and (marker is None or marker in log)
    # Guiced reports teardown exceptions in logs; a zero exit alone is insufficient.
    passed = passed and not re.search(r'Pre-destroy services execution completed.*Failed: [1-9]', log)
    passed = passed and 'RejectedExecutionException' not in log
    results.append({'check': name, 'passed': passed, 'exit_code': result.returncode})
    (output / 'results.json').write_text(json.dumps(results, indent=2), encoding='utf-8')
    if not passed:
        print('\n'.join(log.splitlines()[-70:]))
        raise SystemExit(f'{name} failed; see {output}')
    return log


def container(image, options):
    result = command([docker, 'run', '-d', *options, image], 180)
    if result.returncode:
        raise RuntimeError(result.stderr)
    identifier = result.stdout.strip()
    containers.append(identifier)
    return identifier


def port(identifier, container_port):
    result = command([docker, 'port', identifier, f'{container_port}/tcp'])
    result.check_returncode()
    return result.stdout.strip().rsplit(':', 1)[1]


def wait_ready(identifier, check=None, log_marker=None):
    deadline = time.monotonic() + 90
    while True:
        # RabbitMQ CLI commands can create a root-owned Erlang cookie before the entrypoint
        # finishes initialization. Observe its startup log before issuing any CLI commands.
        result = command([docker, 'logs', identifier] if log_marker else [docker, 'exec', identifier, *check], 15)
        if (log_marker in result.stdout + result.stderr) if log_marker else (result.returncode == 0):
            return
        if time.monotonic() > deadline:
            logs = command([docker, 'logs', identifier])
            raise RuntimeError('Container did not become ready: ' + (logs.stdout + logs.stderr)[-5000:])
        time.sleep(1)


def check_broker(suffix, name, log):
    if suffix == 'kafka':
        topic = re.search(r'KAFKA_VERIFIED_TOPIC=(kotlin-[0-9a-f-]+)', log).group(1)
        offsets = run(name + '-broker-offset', [docker, 'exec', kafka, '/opt/kafka/bin/kafka-consumer-groups.sh',
            '--bootstrap-server', 'localhost:9094', '--group', 'kotlin-example', '--describe'])
        assert re.search(re.escape(topic) + r'\s+0\s+3\s+4\s+1\b', offsets), 'Shutdown work must remain uncommitted'
    elif suffix == 'rabbitmq':
        queue = re.search(r'RABBITMQ_VERIFIED_QUEUE=(kotlin-[0-9a-f-]+)', log).group(1)
        queues = run(name + '-broker-queue', [docker, 'exec', rabbit, 'rabbitmqctl', 'list_queues',
            'name', 'messages_ready', 'messages_unacknowledged', '--formatter', 'json'])
        row = next(x for x in json.loads(queues) if x['name'] == queue)
        assert row['messages_ready'] == 1 and row['messages_unacknowledged'] == 0, 'Shutdown delivery must be requeued'


try:
    if 'mailclient' in args.examples:
        mail = container(args.mailpit_image, ['-p', '127.0.0.1::1025', '-p', '127.0.0.1::8025'])
        env.update(MAIL_KOTLIN_MAIL_HOSTNAME='127.0.0.1', MAIL_KOTLIN_MAIL_PORT=port(mail, 1025),
                   KOTLIN_MAILPIT_API='http://127.0.0.1:' + port(mail, 8025))
        wait_ready(mail, ['/mailpit', 'readyz'])
    if 'kafka' in args.examples:
        with socket.socket() as reservation:
            reservation.bind(('127.0.0.1', 0))
            host_port = reservation.getsockname()[1]
        # An internal listener lets independent broker CLI checks avoid host-port translation.
        options = ['-p', f'127.0.0.1:{host_port}:9092']
        for key, value in {
            'KAFKA_NODE_ID': '1', 'KAFKA_PROCESS_ROLES': 'broker,controller',
            'KAFKA_LISTENERS': 'EXTERNAL://:9092,CONTROLLER://:9093,INTERNAL://:9094',
            'KAFKA_ADVERTISED_LISTENERS': f'EXTERNAL://127.0.0.1:{host_port},INTERNAL://localhost:9094',
            'KAFKA_LISTENER_SECURITY_PROTOCOL_MAP': 'EXTERNAL:PLAINTEXT,INTERNAL:PLAINTEXT,CONTROLLER:PLAINTEXT',
            'KAFKA_INTER_BROKER_LISTENER_NAME': 'INTERNAL', 'KAFKA_CONTROLLER_LISTENER_NAMES': 'CONTROLLER',
            'KAFKA_CONTROLLER_QUORUM_VOTERS': '1@localhost:9093', 'KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR': '1',
            'KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR': '1', 'KAFKA_TRANSACTION_STATE_LOG_MIN_ISR': '1',
            'KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS': '0',
        }.items():
            options += ['-e', f'{key}={value}']
        kafka = container(args.kafka_image, options)
        env['KAFKA_KOTLIN_KAFKA_BOOTSTRAP_SERVERS'] = f'127.0.0.1:{host_port}'
        wait_ready(kafka, ['/opt/kafka/bin/kafka-topics.sh', '--bootstrap-server', 'localhost:9094', '--list'])
    if 'rabbitmq' in args.examples:
        rabbit = container(args.rabbitmq_image, ['-p', '127.0.0.1::5672', '-e', 'RABBITMQ_SERVER_ADDITIONAL_ERL_ARGS=+S 2:2 +A 4', '-e', 'RABBITMQ_DEFAULT_USER=example',
            '-e', 'RABBITMQ_DEFAULT_PASS=example-fixture'])
        env.update(RABBITMQ_KOTLIN_RABBIT_HOST='127.0.0.1', RABBITMQ_KOTLIN_RABBIT_PORT=port(rabbit, 5672),
                   RABBITMQ_KOTLIN_RABBIT_USER='example', RABBITMQ_KOTLIN_RABBIT_PASSWORD='example-fixture')
        wait_ready(rabbit, log_marker='Server startup complete')
    for folder, suffix in [('MailClient', 'mailclient'), ('Kafka', 'kafka'), ('RabbitMQ', 'rabbitmq'), ('WebSockets', 'websockets')]:
        if suffix not in args.examples:
            continue
        application = root.parent / folder / "Kotlin"
        artifact = application / 'target' / f'kotlin-{suffix}-example-2.7.0-SNAPSHOT.jar'
        deps = application / 'target/libs/2.7.0-SNAPSHOT'
        if not artifact.is_file() or not deps.is_dir():
            raise RuntimeError('Build first: ./mvnw -B -ntp verify')
        module_path = os.pathsep.join([str(artifact), str(deps)])
        entry = f'com.guicedee.examples.kotlin.{suffix}/com.guicedee.examples.kotlin.{suffix}.{folder}Example'
        marker = f'KOTLIN_{suffix.upper()}_OK'
        run(suffix + '-validate-modules', [java, '--module-path', module_path, '--validate-modules'])
        log = run(suffix + '-module-path', [java, '--module-path', module_path, '-m', entry, '--verify'], marker)
        check_broker(suffix, suffix + '-module-path', log)
        for kind, image, launcher in [
            ('moditect', application / 'target' / args.moditect_directory, f'kotlin-{suffix}-example'),
            ('maven-jlink', application / 'JLink/target/maven-jlink/default', 'example'),
        ]:
            image_java = image / 'bin' / ('java.exe' if os.name == 'nt' else 'java')
            launcher = image / 'bin' / (launcher + ('.bat' if os.name == 'nt' else ''))
            run(suffix + '-' + kind + '-validate', [str(image_java), '--validate-modules'])
            log = run(suffix + '-' + kind, [str(launcher), '--verify'], marker)
            check_broker(suffix, suffix + '-' + kind, log)
except BaseException as error:
    results.append({'check': 'verification', 'passed': False, 'error': str(error)})
    (output / 'results.json').write_text(json.dumps(results, indent=2), encoding='utf-8')
    raise
finally:
    cleanup_errors = []
    for identifier in reversed(containers):
        command([docker, 'stop', '--time', '5', identifier], 30)
        result = command([docker, 'rm', '--force', identifier], 30)
        if result.returncode:
            cleanup_errors.append(result.stderr)
    if cleanup_errors:
        raise RuntimeError('Could not remove owned fixture containers: ' + '\n'.join(cleanup_errors))
print(f'Messaging verification passed: {output}')
