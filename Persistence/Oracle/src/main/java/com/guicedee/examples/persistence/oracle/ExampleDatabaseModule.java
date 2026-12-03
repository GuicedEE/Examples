package com.guicedee.examples.persistence.oracle;

import com.guicedee.client.Environment;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.implementations.oracle.OracleConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;

import java.util.Properties;

/**
 * DatabaseModule subclass pointing to the "exampledb" persistence unit using Oracle.
 * Registered via SPI in module-info.java.
 */
public class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "exampledb";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new OracleConnectionBaseInfo()
                .setServerName(Environment.getSystemPropertyOrEnvironment("DB_HOST", "localhost"))
                .setPort(Environment.getSystemPropertyOrEnvironment("DB_PORT", "1521"))
                .setDatabaseName(Environment.getSystemPropertyOrEnvironment("DB_NAME", "FREEPDB1"))
                .setUsername(Environment.getSystemPropertyOrEnvironment("DB_USER", "exampleuser"))
                .setPassword(Environment.getSystemPropertyOrEnvironment("DB_PASSWORD", "examplepassword"));
    }
}
