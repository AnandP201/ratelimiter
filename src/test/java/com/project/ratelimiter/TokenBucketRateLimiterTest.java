package com.project.ratelimiter;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.*;
import redis.clients.jedis.Jedis;

import static org.assertj.core.api.Assertions.assertThat;

public class TokenBucketRateLimiterTest {

    private static RedisContainer redisContainer;
    private Jedis jedis;

    @BeforeAll
    static void startContainer(){
        redisContainer = new RedisContainer("redis:latest");
        redisContainer.withExposedPorts(6379).start();
    }

    @BeforeEach
    void setup(){
        jedis = new Jedis(redisContainer.getHost(),redisContainer.getFirstMappedPort());
        jedis.flushAll();
    }

    @AfterEach
    void teardown(){
        jedis.close();
    }

    @AfterAll
    static void stopContainer(){
        redisContainer.stop();
    }

    @Test
    void shouldAllowRequestsWithinTheBucketCapacity(){
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(jedis, 5, 1.0);
        for(int i=1;i<=5;i++){
            assertThat(rateLimiter.isAllowed("user-1"))
                    .withFailMessage("Request "+i+" should be allowed within bucket capacity.")
                    .isTrue();
        }
    }

}
