package com.identity.identityservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "identity.provider.base-url=http://localhost:9090",
        "notification.service.base-url=http://localhost:8081",
        "sms.service.base-url=http://localhost:8082"
})
class IdentityServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
