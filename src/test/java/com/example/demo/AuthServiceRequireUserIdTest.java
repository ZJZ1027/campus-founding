package com.example.demo;

import com.example.demo.common.BusinessException;
import com.example.demo.user.AuthService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class AuthServiceRequireUserIdTest {
    @Autowired
    private AuthService authService;

    @Test
    public void requireUserId_whenTokenMissing_shouldThrow(){
        Assertions.assertThrows(BusinessException.class,()-> {
            authService.requireUserId("not-exist-token-xxx");
        });
    }
}
