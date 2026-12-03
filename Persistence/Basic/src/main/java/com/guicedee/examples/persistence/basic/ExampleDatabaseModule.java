package com.guicedee.examples.persistence.basic;

import com.guicedee.client.Environment;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.implementations.postgres.PostgresConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;

import java.util.Properties;

/**
 * DatabaseModule subclass pointing to the "exampledb" persistence unit.
 * Registered via SPI in module-info.java.
 */
public class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "exampledb";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new PostgresConnectionBaseInfo()
                .setServerName(Environment.getSystemPropertyOrEnvironment("DB_HOST", "localhost"))
                .setPort(Environment.getSystemPropertyOrEnvironment("DB_PORT", "5432"))
                .setDatabaseName(Environment.getSystemPropertyOrEnvironment("DB_NAME", "exampledb"))
                .setUsername(Environment.getSystemPropertyOrEnvironment("DB_USER", "exampleuser"))
                .setPassword(Environment.getSystemPropertyOrEnvironment("DB_PASSWORD", "examplepassword"));
    }
}
