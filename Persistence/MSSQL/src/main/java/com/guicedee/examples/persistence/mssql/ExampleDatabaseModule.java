package com.guicedee.examples.persistence.mssql;

import com.guicedee.client.Environment;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.implementations.sqlserver.SqlServerConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;

import java.util.Properties;

/**
 * DatabaseModule subclass pointing to the "exampledb" persistence unit using SQL Server.
 * Registered via SPI in module-info.java.
 */
public class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "exampledb";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new SqlServerConnectionBaseInfo()
                .setTrustServerCertificate(true)
                .setServerName(Environment.getSystemPropertyOrEnvironment("DB_HOST", "localhost"))
                .setPort(Environment.getSystemPropertyOrEnvironment("DB_PORT", "1433"))
                .setDatabaseName(Environment.getSystemPropertyOrEnvironment("DB_NAME", "exampledb"))
                .setUsername(Environment.getSystemPropertyOrEnvironment("DB_USER", "sa"))
                .setPassword(Environment.getSystemPropertyOrEnvironment("DB_PASSWORD", "YourStrong!Passw0rd"));
    }
}
