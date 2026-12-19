module com.guicedee.examples.cdi.basic {
    requires com.guicedee.cdi;
    requires jakarta.cdi;
    requires jakarta.inject;
    requires jakarta.interceptor;
    requires com.guicedee.nativeimage;
    requires transitive com.guicedee.guicedinjection;

    exports com.guicedee.examples.cdi.basic;

    provides com.guicedee.client.services.lifecycle.IGuiceModule with
            com.guicedee.examples.cdi.basic.GreetingModule;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.examples.cdi.basic.GreetingModule;

    opens com.guicedee.examples.cdi.basic to
            com.google.guice;
}
