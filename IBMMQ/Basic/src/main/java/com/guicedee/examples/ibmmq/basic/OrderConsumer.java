package com.guicedee.examples.ibmmq.basic;

import com.guicedee.ibmmq.IBMMQConsumer;
import com.guicedee.ibmmq.IBMMQQueueDefinition;
import com.guicedee.ibmmq.IBMMQQueueOptions;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import java.util.concurrent.CompletableFuture;

/**
 * Consumes messages from the "DEV.QUEUE.1" queue.
 * Discovered automatically via ClassGraph.
 */
@IBMMQQueueDefinition(value = "DEV.QUEUE.1", options = @IBMMQQueueOptions(worker = true))
public class OrderConsumer implements IBMMQConsumer {
    private static volatile ExpectedOrder expectedOrder;

    private record ExpectedOrder(String body, String correlationId, CompletableFuture<Void> receipt) {}

    static CompletableFuture<Void> expectOrder(String body, String correlationId) {
        var receipt = new CompletableFuture<Void>();
        expectedOrder = new ExpectedOrder(body, correlationId, receipt);
        return receipt;
    }

    @Override
    public void consume(Message message) {
        try {
            if (message instanceof TextMessage tm) {
                String body = tm.getText();
                System.out.println("Received order event: " + body);
                ExpectedOrder verification = expectedOrder;
                if (verification != null && verification.correlationId().equals(tm.getJMSCorrelationID())) {
                    if (verification.body().equals(body)) {
                        verification.receipt().complete(null);
                    } else {
                        verification.receipt().completeExceptionally(
                                new IllegalStateException("The received IBM MQ order did not match the published order"));
                    }
                }
            } else {
                System.out.println("Received message: " + message.getJMSMessageID());
            }
        } catch (JMSException e) {
            throw new RuntimeException("Failed to process message", e);
        }
    }
}
