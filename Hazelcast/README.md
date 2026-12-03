# Hazelcast examples

| Example | What it demonstrates |
| --- | --- |
| [Server](Server/) · [jlink](Server/JLink/) | Start a Hazelcast-clustered Vert.x server |
| [Client](Client/) · [jlink](Client/JLink/) | Connect to the Hazelcast cluster as a client |
| [Queues](Queues/) · [jlink](Queues/JLink/) | Exchange messages through Hazelcast queues |
| [JCache](JCache/) · [jlink](JCache/JLink/) | Read, refresh, and evict entries using Guiced JCache annotations |

Start [Server](Server/) before running [Client](Client/). The client defaults to `localhost:5701`. [Queues](Queues/) starts its own embedded instance.
