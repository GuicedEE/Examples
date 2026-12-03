# Cerial examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Inject a named serial port connection and use it with a local device |

For the Basic example's `--exchange` mode, set `CERIAL_PORT_1_DEVICE` to the
application end of a disposable serial pair. Configure the peer for 9600
baud, 8 data bits, no parity and 1 stop bit. When the peer reads
`Hello, device!` followed by a newline, have it send
`ACK: Hello, device!` followed by a newline. The launcher prints
`CERIAL_EXCHANGE_OK` after checking the response and releasing the port.
