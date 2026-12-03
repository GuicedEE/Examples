package com.guicedee.examples.persistence.mysql;

import com.guicedee.client.Environment;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.implementations.mysql.MySqlConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;

import java.util.Properties;

/**
 * DatabaseModule subclass pointing to the "exampledb" persistence unit using MySQL.
 * Registered via SPI in module-info.java.
 */
public class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "exampledb";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new MySqlConnectionBaseInfo()
                .setServerName(Environment.getSystemPropertyOrEnvironment("DB_HOST", "localhost"))
                .setPort(Environment.getSystemPropertyOrEnvironment("DB_PORT", "3306"))
                .setDatabaseName(Environment.getSystemPropertyOrEnvironment("DB_NAME", "exampledb"))
                .setUsername(Environment.getSystemPropertyOrEnvironment("DB_USER", "exampleuser"))
                .setPassword(Environment.getSystemPropertyOrEnvironment("DB_PASSWORD", "examplepassword"));
    }
}
