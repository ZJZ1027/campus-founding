package com.example.demo;

import com.example.demo.common.BusinessException;
import com.example.demo.user.AuthService;
import com.example.demo.user.LoginRequest;
import com.example.demo.user.RegisterRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.UUID;

/**
 * 证明会话在 Redis：登出删掉 Key 后，旧 Token 不能再通过校验。
 */
@SpringBootTest
public class AuthServiceLogoutTest {

    @Autowired
    private AuthService authService;

    @Test
    public void logout_whenUseOldToken_shouldThrow() {
        String username = "logout_user_" + UUID.randomUUID().toString().substring(0, 8);

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername(username);
        registerRequest.setPassword("123456");
        registerRequest.setNickname("登出测试");
        authService.register(registerRequest);

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername(username);
        loginRequest.setPassword("123456");
        Map<String, Object> loginResult = authService.login(loginRequest);
        String token = String.valueOf(loginResult.get("token"));

        Assertions.assertDoesNotThrow(() -> authService.requireUserId(token));

        authService.logout(token);

        Assertions.assertThrows(BusinessException.class, () -> authService.requireUserId(token));
    }
}
