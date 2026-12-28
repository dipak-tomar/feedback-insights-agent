package dev.dipak.feedback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FeedbackInsightsApplication {
    public static void main(String[] args) {
        SpringApplication.run(FeedbackInsightsApplication.class, args);
    }
}
