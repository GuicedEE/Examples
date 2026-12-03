package com.guicedee.examples.cdi.basic;

import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

@Interceptor
@Greeting
public class GreetingInterceptor {
    @AroundInvoke
    public Object greet(InvocationContext context) throws Exception {
        if (context.getInterceptorBinding(Greeting.class) == null) {
            throw new IllegalStateException("Missing greeting interceptor binding");
        }
        Object[] arguments = context.getParameters();
        arguments[0] = arguments[0] + " (intercepted)";
        context.setParameters(arguments);
        return "[CDI] " + context.proceed();
    }
}
