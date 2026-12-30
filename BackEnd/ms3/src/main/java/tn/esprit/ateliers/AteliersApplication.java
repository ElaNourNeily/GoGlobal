package tn.esprit.ateliers;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class AteliersApplication {
    public static void main(String[] args) {
        SpringApplication.run(AteliersApplication.class, args);
    }
}
