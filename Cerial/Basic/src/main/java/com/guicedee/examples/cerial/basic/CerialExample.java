package com.guicedee.examples.cerial.basic;

import com.guicedee.cerial.CerialPortConnection;
import com.guicedee.cerial.enumerations.BaudRate;
import com.guicedee.cerial.enumerations.DataBits;
import com.guicedee.cerial.enumerations.FlowControl;
import com.guicedee.cerial.enumerations.Parity;
import com.guicedee.cerial.enumerations.StopBits;
import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.google.inject.Inject;
import com.google.inject.name.Named;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates serial port connectivity with @Named CerialPortConnection injection.
 * Requires a physical serial device or simulator on COM port 1.
 * <p>
 * Configuration is done with CRTP-fluent setters: baud rate, data bits, parity,
 * stop bits, and flow control. Includes automatic reconnect with exponential backoff.
 */
public class CerialExample {
    private static final String GREETING = "Hello, device!";
    @Inject
    @Named("1")
    @SuppressWarnings("rawtypes")
    private CerialPortConnection connection;

    public void connectAndSend() {
        CerialPortConnection<?> serial = configurePort();
        serial.setComPortRead((data, port) -> {
            String message = new String(data, StandardCharsets.UTF_8).trim();
            System.out.println("Received from serial port: " + message);
        });

        serial.connect();
        serial.write(GREETING);
    }

    private CerialPortConnection<?> configurePort() {
        CerialPortConnection<?> serial = connection;
        return serial.setBaudRate(BaudRate.$9600)
                .setDataBits(DataBits.$8)
                .setParity(Parity.None)
                .setStopBits(StopBits.$1)
                .setFlowControl(FlowControl.None);
    }

    private void verifyExchange() throws Exception {
        var response = new CompletableFuture<String>();
        var serial = configurePort();
        serial.setComPortRead((data, port) -> response.complete(new String(data, StandardCharsets.UTF_8).trim()));
        try {
            serial.connect();
            serial.write(GREETING);
            String received = response.get(10, TimeUnit.SECONDS);
            if (!("ACK: " + GREETING).equals(received)) {
                throw new IllegalStateException("Unexpected serial reply: " + received);
            }
        } finally {
            serial.disconnect();
        }
    }

    public static void main(String[] args) throws Exception {
        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.cerial.basic");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        boolean exchange = args.length == 1 && "--exchange".equals(args[0]);
        try {
            CerialExample example = IGuiceContext.get(CerialExample.class);
            if (exchange) {
                example.verifyExchange();
            } else {
                System.out.println("Cerial port connection configured. Run with --exchange to verify a serial fixture.");
            }
        } finally {
            IGuiceContext.instance().destroy();
        }
        if (exchange) {
            System.out.println("CERIAL_EXCHANGE_OK");
        }
    }
}
