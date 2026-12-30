package com.skillforge.competitions;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsCompetitionsApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                MsCompetitionsApplication.class, args
        );
    }
}
