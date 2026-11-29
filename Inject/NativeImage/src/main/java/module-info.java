module com.guicedee.examples.nativeimage.inject {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.nativeimage;

    opens com.guicedee.examples.nativeimage.inject to
            com.google.guice;

    provides com.guicedee.client.services.lifecycle.IGuiceModule with
            com.guicedee.examples.nativeimage.inject.InjectExample.GreetingModule;
    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.nativeimage.inject.InjectExample.StartupHook;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.examples.nativeimage.inject.InjectExample.NativeConfiguration;
}
