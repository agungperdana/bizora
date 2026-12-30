package com.adp.bizora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BizoraApplication {

    public static void main(String[] args) {
        SpringApplication.run(BizoraApplication.class, args);
    }

}
