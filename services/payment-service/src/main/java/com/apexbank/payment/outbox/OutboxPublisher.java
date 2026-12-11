package com.apexbank.payment.outbox;

import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;

@Component
@ConditionalOnProperty(name="OUTBOX_ENABLED", havingValue="true")
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final JdbcTemplate db;
    private final SqsClient sqs;
    private final String queue;
    record PendingEvent(UUID id, String type, String payload) {}

    public OutboxPublisher(JdbcTemplate db, @Qualifier("outboxSqsClient") SqsClient sqs,
                           @Value("${SQS_QUEUE:apexbank-events}") String queue) {
        this.db = db;
        this.sqs = sqs;
        this.queue = queue;
    }

    @Scheduled(fixedDelay=5000, initialDelay=5000)
    public void publish() {
        try {
            var pending = db.query("SELECT id,event_type,payload FROM outbox_events WHERE status='PENDING' ORDER BY created_at,id LIMIT 20",
                (rs, n) -> new PendingEvent(rs.getObject("id", UUID.class), rs.getString("event_type"), rs.getString("payload")));
            if (pending.isEmpty()) return;
            String url = sqs.getQueueUrl(r -> r.queueName(queue)).queueUrl();
            for (var event : pending) {
                // Never mark SENT until the queue acknowledges the send.
                var result = sqs.sendMessage(r -> r.queueUrl(url).messageBody(event.payload())
                    .messageAttributes(Map.of("eventType", MessageAttributeValue.builder()
                        .dataType("String").stringValue(event.type()).build())));
                if (!result.sdkHttpResponse().isSuccessful() || result.messageId() == null) {
                    throw new IllegalStateException("Queue did not acknowledge event");
                }
                db.update("UPDATE outbox_events SET status='SENT' WHERE id=? AND status='PENDING'", event.id());
                log.info("Published event {} ({})", event.id(), event.type());
            }
        } catch (Exception ex) {
            // Pending rows remain eligible for retry. A send/update crash can cause a duplicate.
            log.warn("Outbox publish retry required: {}", ex.getClass().getSimpleName());
        }
    }
}
