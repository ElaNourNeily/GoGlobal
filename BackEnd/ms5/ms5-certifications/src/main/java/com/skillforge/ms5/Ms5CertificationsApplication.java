package com.skillforge.ms5;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class Ms5CertificationsApplication {
    public static void main(String[] args) { SpringApplication.run(Ms5CertificationsApplication.class, args); }
}
