package com.apexbank.notification.service;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;
@Component @ConditionalOnProperty(name="app.sqs.enabled",havingValue="true")
public class SqsConsumer {
 private static final Logger log=LoggerFactory.getLogger(SqsConsumer.class);
 private final SqsClient sqs; private final ObjectMapper mapper; private final NotificationService service; private final String queue;
 public SqsConsumer(@Qualifier("sqsClient") SqsClient sqs,ObjectMapper mapper,NotificationService service,@Value("${app.sqs.queue}") String queue){this.sqs=sqs;this.mapper=mapper;this.service=service;this.queue=queue;}
 @Scheduled(fixedDelay=2000) public void poll(){
  try{
   String url=sqs.getQueueUrl(r->r.queueName(queue)).queueUrl();
   for(var m:sqs.receiveMessage(r->r.queueUrl(url).maxNumberOfMessages(5).waitTimeSeconds(5).visibilityTimeout(60).messageAttributeNames("eventType")).messages()){
    try{var type=m.messageAttributes().get("eventType");if(type==null)throw new IllegalArgumentException("Missing eventType");
     var event=mapper.readValue(m.body(),NotificationService.Event.class);
     service.process(type.stringValue(),event); // returns only after database transaction commits
     sqs.deleteMessage(r->r.queueUrl(url).receiptHandle(m.receiptHandle()));
     log.info("Processed event {} ({})",event.eventId(),type.stringValue());
    }catch(Exception ex){log.warn("Message {} not acknowledged: {}",m.messageId(),ex.getClass().getSimpleName());}
   }
  }catch(Exception ex){log.warn("Queue polling unavailable: {}",ex.getClass().getSimpleName());}
 }
}
