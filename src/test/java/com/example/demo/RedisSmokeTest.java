package com.example.demo;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

@SpringBootTest
class RedisSmokeTest {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void setAndGet() {
        stringRedisTemplate.opsForValue().set("ping:demo", "ok");
        String value = stringRedisTemplate.opsForValue().get("ping:demo");
        Assertions.assertEquals("ok", value);
    }
}
