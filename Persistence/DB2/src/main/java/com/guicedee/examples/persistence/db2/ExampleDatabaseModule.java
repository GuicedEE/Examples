package com.guicedee.examples.persistence.db2;

import com.guicedee.client.Environment;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.implementations.db2.DB2ConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;

import java.util.Properties;

/**
 * DatabaseModule subclass pointing to the "exampledb" persistence unit using DB2.
 * Registered via SPI in module-info.java.
 */
public class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "exampledb";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new DB2ConnectionBaseInfo()
                .setServerName(Environment.getSystemPropertyOrEnvironment("DB_HOST", "localhost"))
                .setPort(Environment.getSystemPropertyOrEnvironment("DB_PORT", "50000"))
                .setDatabaseName(Environment.getSystemPropertyOrEnvironment("DB_NAME", "example"))
                .setUsername(Environment.getSystemPropertyOrEnvironment("DB_USER", "db2inst1"))
                .setPassword(Environment.getSystemPropertyOrEnvironment("DB_PASSWORD", "examplepassword"));
    }
}
