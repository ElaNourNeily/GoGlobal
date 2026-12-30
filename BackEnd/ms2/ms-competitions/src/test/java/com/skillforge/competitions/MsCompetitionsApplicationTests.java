package com.skillforge.competitions;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:competitions-test;MODE=MySQL",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.datasource.username=sa", "eureka.client.enabled=false",
        "skillforge.challenge.events-enabled=false"
})
class MsCompetitionsApplicationTests {

    @Test
    void contextLoads() {
    }

}
