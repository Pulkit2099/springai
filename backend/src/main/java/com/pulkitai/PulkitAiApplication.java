package com.pulkitai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PulkitAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PulkitAiApplication.class, args);
    }
}
