module com.guicedee.examples.auth.ldap {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.ldap;

    exports com.guicedee.examples.auth.ldap;

    opens com.guicedee.examples.auth.ldap to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.ldap.LdapAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.ldap.LdapAuthExample;
}
