package com.guicedee.examples.nativeimage.metadata;

import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import org.graalvm.nativeimage.hosted.RuntimeJNIAccess;
import org.graalvm.nativeimage.hosted.RuntimeProxyCreation;
import org.graalvm.nativeimage.hosted.RuntimeReflection;
import org.graalvm.nativeimage.hosted.RuntimeResourceAccess;
import org.graalvm.nativeimage.hosted.RuntimeSystemProperties;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;

public final class ExampleMetadata implements IGuiceDiscovery<ExampleMetadata>, GuiceNativeConfiguration {
    private static final Set<String> INTERCEPTOR_ANNOTATIONS = Set.of(
            "org.eclipse.microprofile.metrics.annotation.Counted",
            "org.eclipse.microprofile.metrics.annotation.Timed",
            "com.guicedee.telemetry.annotations.Trace",
            "org.eclipse.microprofile.faulttolerance.Retry",
            "org.eclipse.microprofile.faulttolerance.Timeout",
            "org.eclipse.microprofile.faulttolerance.CircuitBreaker",
            "org.eclipse.microprofile.faulttolerance.Bulkhead",
            "org.eclipse.microprofile.faulttolerance.Fallback",
            "org.eclipse.microprofile.faulttolerance.Asynchronous");

    @Override
    public Collection<Class<?>> classes() {
        return ExampleClasses.types();
    }

    @Override
    public Collection<Package> packages() {
        return ExampleClasses.packageTypes().stream().map(Class::getPackage).toList();
    }

    @Override
    public void configure(GuiceNativeRegistration registration) {
        ExampleClasses.systemProperties().forEach(RuntimeSystemProperties::register);
        Class<?>[] types = classes().toArray(Class<?>[]::new);
        registration.reflect(types);
        registration.reflect(ExampleClasses.packageTypes().toArray(Class<?>[]::new));
        registration.reflect(ExampleClasses.frameworkTypes().toArray(Class<?>[]::new));
        for (Class<?> provider : ExampleClasses.serviceTypes()) {
            RuntimeReflection.register(provider);
            RuntimeReflection.register(provider.getDeclaredConstructors());
        }
        for (Class<?> owner : ExampleClasses.fieldTypes()) {
            RuntimeReflection.register(owner.getDeclaredFields());
        }
        for (Class<?> type : ExampleClasses.proxyTypes()) {
            if (type.isInterface()) {
                registration.reflect(type);
                RuntimeProxyCreation.register(type);
            }
        }
        for (Class<?> type : ExampleClasses.jniTypes()) {
            RuntimeJNIAccess.register(type);
            RuntimeJNIAccess.register(type.getDeclaredConstructors());
            RuntimeJNIAccess.register(type.getDeclaredMethods());
            RuntimeJNIAccess.register(type.getDeclaredFields());
        }
        for (Class<?> type : types) {
            if (Arrays.stream(type.getMethods()).anyMatch(method -> intercepted(type, method))) {
                registration.intercept(type, method -> intercepted(type, method));
            }
        }
        var layer = getClass().getModule().getLayer();
        for (var resource : ExampleClasses.resources()) {
            var owner = layer.findModule(resource.module()).orElseThrow();
            RuntimeResourceAccess.addResource(owner, resource.path());
        }
    }

    private static boolean intercepted(Class<?> type, Method method) {
        return method.getDeclaringClass() != Object.class
                && (hasInterceptorAnnotation(type) || hasInterceptorAnnotation(method));
    }

    private static boolean hasInterceptorAnnotation(AnnotatedElement element) {
        return Arrays.stream(element.getDeclaredAnnotations())
                .anyMatch(annotation -> INTERCEPTOR_ANNOTATIONS.contains(
                        annotation.annotationType().getName()));
    }
}
