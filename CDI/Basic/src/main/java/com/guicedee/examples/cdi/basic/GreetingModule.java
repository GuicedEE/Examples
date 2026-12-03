package com.guicedee.examples.cdi.basic;

import com.google.inject.AbstractModule;
import com.guicedee.cdi.CdiAroundInvoke;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;

public final class GreetingModule extends AbstractModule implements IGuiceModule<GreetingModule>, GuiceNativeConfiguration {
    @Override
    protected void configure() {
        CdiAroundInvoke.bind(binder(), GreetingService.class, GreetingInterceptor.class);
    }

    @Override
    public void configure(GuiceNativeRegistration registration) {
        registration.reflect(GreetingInterceptor.class, Greeting.class);
        registration.intercept(GreetingService.class, method -> method.isAnnotationPresent(Greeting.class));
    }
}
