package com.apexbank.notification.config;
import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
@Configuration @ConditionalOnProperty(name="app.sqs.enabled",havingValue="true")
public class SqsConfig {
 @Bean(destroyMethod="close") SqsClient sqsClient(@Value("${app.sqs.endpoint}") String endpoint,@Value("${app.sqs.region}") String region){
  var builder=SqsClient.builder().region(Region.of(region)).overrideConfiguration(c->c.apiCallTimeout(Duration.ofSeconds(20)).apiCallAttemptTimeout(Duration.ofSeconds(15)));
  if(!endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint)).credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local","local")));
  return builder.build();
 }
}
