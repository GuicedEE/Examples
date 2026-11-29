#!/usr/bin/env python3
"""Build a modular native executable next to its Maven JLink counterpart."""

import argparse
from pathlib import Path
import json
import os
import subprocess
import tempfile
from xml.etree import ElementTree
from zipfile import ZipFile

NATIVE = Path(__file__).resolve().parent
EXAMPLES = NATIVE.parent
MODULE = "com.guicedee.examples.nativeimage.metadata"
BUNDLE_MODULES = {
    "org.apache.cxf": "org.apache.cxf",
    "jakarta.xml.bind-api": "jakarta.xml.bind",
    "jaxb-core": "org.glassfish.jaxb.core",
    "jaxb-runtime": "org.glassfish.jaxb.runtime",
}
REFLECTIVE_BINDINGS = {
    "config-core": (
        "io.smallrye.config._private.ConfigLogging_$logger",
        "io.smallrye.config._private.ConfigMessages_$bundle",
        "com.guicedee.microprofile.config.implementations.SmallRyeConfigProvider",
    ),
    "cdi": (
        "com.guicedee.cdi.GuiceCDIBeanManager",
        "com.guicedee.cdi.GuiceCDIBeanManagerAdapterImpl",
        "com.guicedee.cdi.GuiceCDIProvider",
        "com.guicedee.cdi.JakartaCDIProvider",
    ),
    "metrics": ("com.guicedee.metrics.implementations.mp.MPMetricRegistryProvider",),
    "kotlin-reflect": ("kotlin.reflect.jvm.internal.ReflectionFactoryImpl",),
    "org.apache.cxf": (
        "com.ibm.wsdl.extensions.schema.SchemaImpl",
        "com.ibm.wsdl.extensions.soap.SOAPBindingImpl",
        "com.ibm.wsdl.extensions.soap.SOAPBodyImpl",
        "com.ibm.wsdl.extensions.soap.SOAPHeaderImpl",
        "com.ibm.wsdl.extensions.soap.SOAPOperationImpl",
        "com.ibm.wsdl.factory.WSDLFactoryImpl",
        "javax.wsdl.extensions.ExtensibilityElement",
        "javax.wsdl.extensions.soap.SOAPBinding",
        "javax.wsdl.extensions.soap.SOAPBody",
        "javax.wsdl.extensions.soap.SOAPOperation",
        "org.apache.cxf.bus.CXFBusFactory",
        "org.apache.cxf.jaxb.JAXBDataBinding",
        "org.apache.cxf.ws.addressing.JAXWSAConstants",
        "org.apache.cxf.wsdl.WSDLConstants",
    ),
    "websockets": (
        "com.guicedee.vertx.websockets.WebSocketServerOptions",
        "com.guicedee.client.services.websocket.WebSocketMessageReceiver",
        "tools.jackson.databind.ObjectMapper",
    ),
    "vertx-auth-jwt": ("io.vertx.ext.auth.jwt.JWTAuth",),
    "kafka-client": (
        "org.apache.kafka.clients.consumer.CooperativeStickyAssignor",
        "org.apache.kafka.clients.consumer.RangeAssignor",
        "org.apache.kafka.common.metrics.JmxReporter",
        "org.apache.kafka.common.security.oauthbearer.DefaultJwtRetriever",
        "org.apache.kafka.common.security.oauthbearer.DefaultJwtValidator",
        "org.apache.kafka.common.serialization.StringDeserializer",
        "org.apache.kafka.common.serialization.StringSerializer",
    ),
}


def pom(path):
    root = ElementTree.parse(path).getroot()
    for element in root.iter():
        element.tag = element.tag.rsplit("}", 1)[-1]
    return root


def jlink_examples():
    for path in sorted(EXAMPLES.glob("*/*JLink/pom.xml")):
        yield path.parent.relative_to(EXAMPLES).as_posix()


def build(jlink, native_options):
    jlink_dir = EXAMPLES / jlink
    packaging = pom(jlink_dir / "pom.xml")
    launcher = packaging.findtext(".//launcher").partition("=")[2]
    module, _ = launcher.split("/")
    artifact = packaging.findtext("dependencies/dependency/artifactId")
    app = next(
        candidate.parent for candidate in jlink_dir.parent.glob("*/pom.xml")
        if pom(candidate).findtext("artifactId") == artifact
    )
    java_home = os.environ.get("JAVA_HOME")
    if not java_home:
        raise ValueError("Set JAVA_HOME to a GraalVM JDK 25 installation.")
    bin_dir = Path(java_home).resolve() / "bin"
    suffix = ".exe" if os.name == "nt" else ""
    native_image = bin_dir / ("native-image.cmd" if os.name == "nt" else "native-image")
    if not native_image.is_file():
        raise ValueError(f"Native Image was not found at {native_image}")
    output = jlink_dir / "target" / "native-image"
    output.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="build-", dir=output) as scratch_dir:
        scratch = Path(scratch_dir)
        libs = scratch / "libs"
        maven_output = scratch / "maven"
        subprocess.run([
            "mvn", "-B", "-ntp", "-f", str(EXAMPLES / "pom.xml"), "-pl",
            app.relative_to(EXAMPLES).as_posix(), "-am", "-Pnative-example-dependencies",
            "-Dmaven.test.skip=true",
            f"-Dexamples.nativeBuildDirectory={maven_output}",
            f"-Dexamples.runtimeDependencyDirectory={libs}", "package",
        ], check=True, cwd=EXAMPLES)

        source_pom = pom(app / "pom.xml")
        version = source_pom.findtext("version") or source_pom.findtext("parent/version")
        application = maven_output / artifact / f"{artifact}-{version}.jar"
        dependencies = sorted(libs.glob("*.jar"))
        sdk, = libs.glob("nativeimage-*.jar")
        dependencies.remove(sdk)  # The Native Image builder supplies the SDK module.
        build_metadata(bin_dir, scratch, sdk, application, dependencies, module)

        module_path = os.pathsep.join(map(str, [scratch / "metadata", application, *dependencies]))
        extra_options = dependency_options(dependencies)
        executable = scratch / (artifact + suffix)
        arguments = [
            "--no-fallback",
            "--features=com.guicedee.nativeimage.GuiceNativeFeature",
            "--initialize-at-run-time=io.netty",
            "-H:+UnlockExperimentalVMOptions", "-H:+SharedArenaSupport",
            "-H:-UnlockExperimentalVMOptions",
            *extra_options, *native_options,
            "--module-path", module_path, "--add-modules", MODULE,
            "--module", launcher, "-o", str(executable),
        ]
        argfile = scratch / "native-image.args"
        argfile.write_text(
            "\n".join(json.dumps(argument, ensure_ascii=False) for argument in arguments),
            encoding="utf-8",
        )
        subprocess.run([str(native_image), f"@{argfile}"], check=True, cwd=EXAMPLES)
        for sidecar in scratch.iterdir():
            if sidecar.suffix in {".so", ".dll", ".dylib"}:
                sidecar.replace(output / sidecar.name)
        destination = output / executable.name
        executable.replace(destination)
        print(destination, flush=True)


def build_metadata(bin_dir, scratch, sdk, application, dependencies, module):
    service = "com.guicedee.client.services.IGuiceDiscovery"
    configuration = "com.guicedee.nativeimage.GuiceNativeConfiguration"
    provider = f"{MODULE}.ExampleMetadata"
    descriptor = scratch / "module-info.java"
    descriptor.write_text(f"""module {MODULE} {{
    requires {module};
    requires com.guicedee.client;
    requires com.guicedee.nativeimage;
    requires static org.graalvm.nativeimage;
    provides {service} with {provider};
    provides {configuration} with {provider};
}}
""", encoding="utf-8")
    with ZipFile(application) as jar:
        entries = sorted(jar.namelist())
    classes = [
        entry.removesuffix(".class").replace("/", ".")
        for entry in entries if entry.endswith(".class") and not entry.startswith("META-INF/")
        and entry != "module-info.class"
    ]
    framework_types = []
    jni_types = []
    proxy_types = []
    system_properties = {"GUICEDEE_DISCOVERY_MODE": "spi"}
    uses_cxf = any(jar.name.startswith("org.apache.cxf-") for jar in dependencies)
    resources = [(module, entry) for entry in entries if not entry.endswith(("/", ".class"))
                 and not entry.startswith(("META-INF/maven/", "META-INF/services/"))]
    # Keep reflective injection available in GuicedEE integrations and Kotlin example
    # support modules. Inspect bytecode here, before the closed-world image is built.
    injection_annotations = (
        b"Lcom/google/inject/Inject;", b"Ljakarta/inject/Inject;",
        b"Lcom/google/inject/Provides;",
    )
    for dependency in dependencies:
        for artifact, names in REFLECTIVE_BINDINGS.items():
            version = dependency.name.removeprefix(artifact + "-")
            if version != dependency.name and version[:1].isdigit():
                framework_types.extend(names)
        with ZipFile(dependency) as jar:
            members = sorted(jar.namelist())
            if dependency.name.startswith("vertx-auth-jwt-"):
                classes.append("com.guicedee.vertx.auth.jwt.JwtAuthenticationProvider")
            if dependency.name.startswith("swagger-ui-"):
                resources.extend(("com.guicedee.swaggerui", entry) for entry in members
                                 if entry.startswith("swagger/") and not entry.endswith("/"))
            if uses_cxf and dependency.name.startswith("angus-activation-"):
                # Activation resolves its provider class names dynamically.
                activation_providers = {
                    "jakarta.activation.spi.MailcapRegistryProvider":
                        "org.eclipse.angus.activation.MailcapRegistryProviderImpl",
                    "jakarta.activation.spi.MimeTypeRegistryProvider":
                        "org.eclipse.angus.activation.MimeTypeRegistryProviderImpl",
                }
                system_properties.update(activation_providers)
                framework_types.extend(activation_providers.values())
                resources.extend(("org.eclipse.angus.activation", entry) for entry in members
                                 if entry.startswith(("META-INF/mailcap", "META-INF/mime.types")))
            if uses_cxf and dependency.name.startswith("woodstox-core-"):
                # CXF needs the secure XML input limits provided by Woodstox.
                xml_factories = {
                    "javax.xml.stream.XMLInputFactory": "com.ctc.wstx.stax.WstxInputFactory",
                    "javax.xml.stream.XMLOutputFactory": "com.ctc.wstx.stax.WstxOutputFactory",
                }
                system_properties.update(xml_factories)
                framework_types.extend(xml_factories.values())
            if uses_cxf and dependency.name.startswith("jaxb-core-"):
                framework_types.extend((
                    "org.glassfish.jaxb.core.v2.model.nav.ReflectionNavigator",
                    "org.glassfish.jaxb.core.marshaller.MinimumEscapeHandler",
                    "org.glassfish.jaxb.core.marshaller.NoEscapeHandler",
                ))
                proxy_types.append("org.glassfish.jaxb.core.marshaller.CharacterEscapeHandler")
            if uses_cxf and dependency.name.startswith("jaxb-runtime-"):
                framework_types.extend((
                    "org.glassfish.jaxb.runtime.v2.runtime.JAXBContextImpl",
                    "org.glassfish.jaxb.runtime.v2.runtime.JaxBeanInfo",
                ))
                # JAXB's TXW schema generator creates proxies from these interfaces.
                proxy_types.extend(entry.removesuffix(".class").replace("/", ".")
                                   for entry in members
                                   if entry.startswith("org/glassfish/jaxb/runtime/v2/schemagen/xmlschema/")
                                   and entry.endswith(".class") and not entry.endswith("/package-info.class"))
            if dependency.name.startswith("org.apache.cxf-"):
                proxy_types.extend((
                    "org.apache.cxf.binding.soap.wsdl.extensions.SoapBinding",
                    "org.apache.cxf.binding.soap.wsdl.extensions.SoapBody",
                    "org.apache.cxf.binding.soap.wsdl.extensions.SoapOperation",
                    "org.apache.cxf.common.jaxb.JAXBBeanInfo",
                    "org.apache.cxf.common.jaxb.JAXBContextProxy",
                ))
                extensions = "META-INF/cxf/bus-extensions.txt"
                resources.extend(("org.apache.cxf", entry) for entry in members
                                 if entry.endswith(".xsd")
                                 or (entry.startswith("META-INF/cxf/") and not entry.endswith("/"))
                                 or entry in ("META-INF/services/org.apache.cxf.bus.factory",
                                              "META-INF/services/javax.wsdl.factory.WSDLFactory"))
                entries_in_jar = set(members)
                for line in jar.read(extensions).decode("utf-8").splitlines():
                    names = line.strip().split(":")[:2]
                    framework_types.extend(name for name in names
                                           if name.replace(".", "/") + ".class" in entries_in_jar)
            if dependency.name.startswith("jSerialComm-"):
                jni_types.extend(("com.fazecast.jSerialComm.SerialPort",
                                  "com.fazecast.jSerialComm.SerialPortInvalidPortException"))
                resources.extend(("com.fazecast.jSerialComm", entry) for entry in members
                                 if entry.endswith((".so", ".dll", ".jnilib", ".dylib")))
            for entry in members:
                if entry.startswith("com/guicedee/") and entry.endswith(".class"):
                    name = entry.removesuffix(".class").replace("/", ".")
                    if entry.startswith("com/guicedee/examples/"):
                        classes.append(name)
                    elif has_annotation(jar, entry, injection_annotations):
                        framework_types.append(name)
                if dependency.name.startswith("kotlin-stdlib-") and entry.endswith(".kotlin_builtins"):
                    resources.append(("kotlin.stdlib", entry))
    class_names = ",\n            ".join(map(json.dumps, classes))
    framework_names = ",\n            ".join(map(json.dumps, sorted(set(framework_types))))
    jni_names = ",\n            ".join(map(json.dumps, jni_types))
    proxy_names = ",\n            ".join(map(json.dumps, proxy_types))
    property_pairs = ",\n            ".join(
        f"{json.dumps(key)}, {json.dumps(value)}" for key, value in system_properties.items()
    )
    resource_names = ",\n            ".join(
        f"new Resource({json.dumps(owner)}, {json.dumps(path)})" for owner, path in resources
    )
    generated = scratch / "ExampleClasses.java"
    generated.write_text(f"""package {MODULE};

import java.util.List;
import java.util.Map;

final class ExampleClasses {{
    record Resource(String module, String path) {{}}

    static Map<String, String> systemProperties() {{
        return Map.of(
            {property_pairs}
        );
    }}

    static List<Class<?>> types() {{
        return List.<String>of(
            {class_names}
        ).stream().map(ExampleClasses::load).toList();
    }}

    static List<Resource> resources() {{
        return List.of(
            {resource_names}
        );
    }}

    static List<Class<?>> frameworkTypes() {{
        return List.<String>of(
            {framework_names}
        ).stream().map(ExampleClasses::load).toList();
    }}

    static List<Class<?>> jniTypes() {{
        return List.<String>of(
            {jni_names}
        ).stream().map(ExampleClasses::load).toList();
    }}

    static List<Class<?>> proxyTypes() {{
        return List.<String>of(
            {proxy_names}
        ).stream().map(ExampleClasses::load).toList();
    }}

    private static Class<?> load(String name) {{
        try {{
            return Class.forName(name, false, ExampleClasses.class.getClassLoader());
        }} catch (ClassNotFoundException failure) {{
            throw new IllegalStateException("Missing native metadata target " + name, failure);
        }}
    }}
}}
""", encoding="utf-8")
    subprocess.run([
        str(bin_dir / "javac"), "--module-path",
        os.pathsep.join(map(str, [sdk, application, *dependencies])),
        "-d", str(scratch / "metadata"), str(descriptor), str(generated),
        str(NATIVE / "ExampleMetadata.java"),
    ], check=True)


def dependency_options(dependencies):
    options = []
    bundles = []
    uses_cxf = any(jar.name.startswith("org.apache.cxf-") for jar in dependencies)
    for jar in dependencies:
        if jar.name.startswith("netty-common-"):
            options += [
                "--add-opens=io.netty.common/io.netty.util=org.graalvm.nativeimage.builder",
                "--add-opens=io.netty.common/io.netty.util.internal.svm=org.graalvm.nativeimage.builder",
            ]
        if jar.name.startswith("angus-activation-"):
            options += [
                "--add-reads=org.eclipse.angus.activation=org.graalvm.nativeimage",
                "--add-opens=org.eclipse.angus.activation/org.eclipse.angus.activation.nativeimage=org.graalvm.nativeimage.builder",
            ]
        if jar.name.startswith("kafka-client-"):
            # GraalVM 25's trivial inliner can fail on this client with an
            # "unexpected encoding" error (oracle/graal#10199).
            options += [
                "-H:+UnlockExperimentalVMOptions", "-H:-AOTTrivialInline",
                "-H:-UnlockExperimentalVMOptions",
            ]
        if jar.name.startswith("jSerialComm-"):
            options.append("--enable-native-access=com.fazecast.jSerialComm")
        if jar.name.startswith("hibernate-core-"):
            # Hibernate can use reflective property access for these examples
            # without its runtime Byte Buddy code generator.
            options += [
                "-H:+UnlockExperimentalVMOptions",
                "-H:ServiceLoaderFeatureExcludeServices=org.hibernate.bytecode.spi.BytecodeProvider",
                "-H:-UnlockExperimentalVMOptions",
            ]
        if uses_cxf:
            for artifact, module in BUNDLE_MODULES.items():
                if jar.name.startswith(artifact + "-"):
                    with ZipFile(jar) as archive:
                        bundles.extend(module + ":" + name.removesuffix(".properties").replace("/", ".")
                                       for name in archive.namelist() if name.endswith("/Messages.properties"))
    if bundles:
        options += [
            "-H:+UnlockExperimentalVMOptions",
            "-H:IncludeResourceBundles=" + ",".join(sorted(bundles)),
            "-H:-UnlockExperimentalVMOptions",
        ]
    return options


def has_annotation(jar, entry, annotations):
    bytecode = jar.read(entry)
    return any(annotation in bytecode for annotation in annotations)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jlink", nargs="?", choices=list(jlink_examples()))
    parser.add_argument("--list", action="store_true", help="list the matching jlink modules")
    parser.add_argument("--native-option", action="append", default=[], help="pass a flag to native-image")
    args = parser.parse_args()
    if args.list:
        print(*jlink_examples(), sep="\n")
    elif args.jlink:
        try:
            build(args.jlink, args.native_option)
        except subprocess.CalledProcessError as failure:
            parser.exit(failure.returncode, f"{args.jlink}: {Path(failure.cmd[0]).name} failed (exit {failure.returncode}).\n")
        except (OSError, ValueError) as failure:
            parser.exit(1, f"{args.jlink}: {failure}\n")
    else:
        parser.error("select a jlink module or use --list")


if __name__ == "__main__":
    main()
