package com.apexbank.notification.service;

import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.*;

class SqsConsumerTest {
    private final SqsClient sqs = mock(SqsClient.class);
    private final ObjectMapper mapper = mock(ObjectMapper.class);
    private final NotificationService service = mock(NotificationService.class);
    private final SqsConsumer consumer = new SqsConsumer(sqs, mapper, service, "apexbank-events");
    private static final String URL = "https://example.invalid/apexbank-events";
    private static final String TYPE = "PAYMENT_COMPLETED";

    @BeforeEach
    void queueUrl() {
        when(sqs.getQueueUrl(ArgumentMatchers.<Consumer<GetQueueUrlRequest.Builder>>any()))
            .thenReturn(GetQueueUrlResponse.builder().queueUrl(URL).build());
    }

    private void messages(Message... messages) {
        when(sqs.receiveMessage(ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenReturn(ReceiveMessageResponse.builder().messages(messages).build());
    }

    private Message validMessage() {
        return Message.builder().messageId("demo-message").receiptHandle("demo-receipt")
            .body("{}")
            .messageAttributes(Map.of("eventType", MessageAttributeValue.builder()
                .dataType("String").stringValue(TYPE).build())).build();
    }

    private void verifyNoDelete() {
        verify(sqs, never()).deleteMessage(ArgumentMatchers.<Consumer<DeleteMessageRequest.Builder>>any());
    }

    @Test
    void emptyQueueDoesNotProcessOrDelete() {
        messages();
        consumer.poll();
        verify(sqs).getQueueUrl(ArgumentMatchers.<Consumer<GetQueueUrlRequest.Builder>>any());
        verify(sqs).receiveMessage(ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any());
        verifyNoInteractions(service, mapper);
        verifyNoDelete();
    }

    @Test
    void acknowledgesOnlyAfterSuccessfulProcessing() {
        NotificationService.Event event = mock(NotificationService.Event.class);
        when(mapper.readValue("{}", NotificationService.Event.class)).thenReturn(event);
        messages(validMessage());
        consumer.poll();
        InOrder order = inOrder(service, sqs);
        order.verify(service).process(TYPE, event);
        order.verify(sqs).deleteMessage(ArgumentMatchers.<Consumer<DeleteMessageRequest.Builder>>any());
    }

    @Test
    void missingEventTypeIsNotAcknowledged() {
        messages(Message.builder().messageId("invalid-message").receiptHandle("receipt").body("{}").build());
        consumer.poll();
        verifyNoInteractions(service, mapper);
        verifyNoDelete();
    }

    @Test
    void processingFailureIsNotAcknowledged() {
        NotificationService.Event event = mock(NotificationService.Event.class);
        when(mapper.readValue("{}", NotificationService.Event.class)).thenReturn(event);
        doThrow(new IllegalStateException("simulated processing failure")).when(service).process(TYPE, event);
        messages(validMessage());
        consumer.poll();
        verify(service).process(TYPE, event);
        verifyNoDelete();
    }

    @Test
    void queueFailureDoesNotProcessOrDelete() {
        when(sqs.receiveMessage(ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenThrow(new IllegalStateException("simulated queue failure"));
        consumer.poll();
        verify(sqs).receiveMessage(ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any());
        verifyNoInteractions(service, mapper);
        verifyNoDelete();
    }
}
