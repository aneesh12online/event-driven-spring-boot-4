package com.tripdesk.ch06;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

@Configuration(proxyBeanMethods = false)
public class ErrorHandlingConfig {

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafka) {
        // failed records go to "<topic>-dlt" after the retries run out
        var recoverer = new DeadLetterPublishingRecoverer(kafka);
        var backOff = new ExponentialBackOff(200, 2.0);
        backOff.setMaxAttempts(3);

        var handler = new DefaultErrorHandler(recoverer, backOff);
        // retrying bad data cannot fix it
        handler.addNotRetryableExceptions(InvalidStayException.class);
        return handler;
    }
}
