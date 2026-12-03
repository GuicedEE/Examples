# Persistence examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Use Hibernate Reactive and Mutiny sessions |
| [Kotlin](Kotlin/README.md) · [jlink](Kotlin/JLink/) | Run and cancel Hibernate Reactive transactions against PostgreSQL using coroutines |
| [Cassandra](Cassandra/) · [jlink](Cassandra/JLink/) | Connect to a Cassandra cluster |
| [DB2](DB2/) · [jlink](DB2/JLink/) | Configure reactive persistence for Db2 |
| [MSSQL](MSSQL/) · [jlink](MSSQL/JLink/) | Configure reactive persistence for SQL Server |
| [MongoDB](MongoDB/) · [jlink](MongoDB/JLink/) | Use the Vert.x MongoDB client |
| [MySQL](MySQL/) · [jlink](MySQL/JLink/) | Configure reactive persistence for MySQL |
| [Oracle](Oracle/) · [jlink](Oracle/JLink/) | Configure reactive persistence for Oracle Database |
| [Redis](Redis/) · [jlink](Redis/JLink/) | Connect to Redis using standalone, Sentinel, cluster, or TLS configuration |

Start the database for the example you select. The Java [Basic](Basic/) example defaults to PostgreSQL at `localhost:5432/exampledb`. Basic, Db2, SQL Server, MySQL, and Oracle use `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD` for their reactive connection pools. If you set `DB_URL` for the persistence unit, point it at the same database.
