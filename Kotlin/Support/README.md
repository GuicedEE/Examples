# Kotlin example support

Shared example code for MailClient, Kafka, RabbitMQ and WebSockets. This is a local example
library, not a separately published integration artifact. It supplies Config injection,
Health checks, a coroutine-safe explicit tracing helper and executable verification utilities.

Each application registers both its own module and this module for scanning. Only the HTTP
server configurator is an SPI, and it is dual-registered. `Work` deliberately suspends to
verify call-scope identity and trace restoration. `Verification` boots the actual GuicedEE
runtime, enables in-memory trace exporters, checks config precedence and readiness changes,
and restores test properties after shutdown.

The unit test checks readiness before initialization and when administratively disabled.
Each application's integration test checks real transport, configuration and trace behavior.
