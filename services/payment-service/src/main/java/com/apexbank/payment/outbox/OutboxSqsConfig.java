package com.apexbank.payment.outbox;

import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="OUTBOX_ENABLED", havingValue="true")
public class OutboxSqsConfig {
    @Bean(destroyMethod="close")
    SqsClient outboxSqsClient(@Value("${SQS_ENDPOINT:}") String endpoint,
                              @Value("${AWS_REGION:us-east-1}") String region) {
        var builder = SqsClient.builder().region(Region.of(region))
            .overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(20))
                .apiCallAttemptTimeout(Duration.ofSeconds(10)));
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")));
        }
        return builder.build();
    }
}
