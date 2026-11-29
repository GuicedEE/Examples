module com.guicedee.examples.nativeimage.rest {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.nativeimage;
    requires com.guicedee.rest;

    opens com.guicedee.examples.nativeimage.rest to
            com.google.guice,
            com.guicedee.rest;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.examples.nativeimage.rest.RestExample.Discovery;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.examples.nativeimage.rest.RestExample.NativeConfiguration;
}
