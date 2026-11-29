package br.com.cinescope.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.cache.type=none",
        "management.health.redis.enabled=false"
})
class CineScopeApplicationTests {

    @Test
    void contextLoads() {
    }
}
