package com.skillforge.evaluations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class EvaluationsApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvaluationsApplication.class, args);
    }
}
