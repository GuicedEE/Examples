package com.guicedee.examples.kotlin.persistence;

import com.guicedee.persistence.ConnectionBaseInfo;
import com.guicedee.persistence.DatabaseModule;
import com.guicedee.persistence.implementations.postgres.PostgresConnectionBaseInfo;
import org.hibernate.jpa.boot.spi.PersistenceUnitDescriptor;
import java.util.Properties;

/** Uses the environment-resolved persistence.xml settings and the shared Guiced Vert.x runtime. */
public final class ExampleDatabaseModule extends DatabaseModule<ExampleDatabaseModule> {
    @Override
    protected String getPersistenceUnitName() {
        return "kotlin-example";
    }

    @Override
    protected ConnectionBaseInfo getConnectionBaseInfo(PersistenceUnitDescriptor unit, Properties properties) {
        return new PostgresConnectionBaseInfo();
    }
}
