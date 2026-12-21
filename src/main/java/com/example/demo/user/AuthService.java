package com.example.demo.user;

import com.example.demo.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * 【手敲】注册 / 登录。
 * tokenStore 已准备好：login 成功后 put(token, userId)，requireUserId 里 get。
 */
@Service
public class AuthService {

    @Value("${app.auth.token-prefix}")
    private String tokenPrefix;
    @Value("${app.auth.token-ttl}")
    private Duration tokenTtl;

    private final UserRepository userRepository;
    private final StringRedisTemplate stringRedisTemplate;
    BCryptPasswordEncoder bCryptPasswordEncoder=new BCryptPasswordEncoder();


    /**
     * 简易登录态：token → userId（第一版不必上 JWT）
     */
    public AuthService(UserRepository userRepository,StringRedisTemplate stringRedisTemplate) {
        this.userRepository = userRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 【手敲】用户名是否已存在 → 保存用户 → 返回用户信息（不要回传密码）。
     */

    public Map<String, Object> register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("用户名已存在");
        }
        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setPassword(bCryptPasswordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        userRepository.save(user);
        return Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "nickname", user.getNickname()
        );
    }

    /**
     * 【手敲】校验用户名密码 → UUID 生成 token 放入 tokenStore → 返回 { token, userId, nickname }
     */
    public Map<String, Object> login(LoginRequest request) {
        UserEntity user=userRepository.findByUsername(request.getUsername()).orElseThrow(()->new BusinessException("用户名或密码错误"));
        if(!bCryptPasswordEncoder.matches(request.getPassword(),user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        String token = UUID.randomUUID().toString();
        stringRedisTemplate.opsForValue().set(tokenPrefix+token,String.valueOf(user.getId()),tokenTtl);
        return Map.of(
                "token", token,
                "userId", user.getId(),
                "nickname", user.getNickname()
        );
    }

    /** 【手敲】tokenStore.get(token)；没有则抛 BusinessException */
    public Long requireUserId(String token) {
        String value=stringRedisTemplate.opsForValue().get(tokenPrefix+token);
        if(value==null || value.isBlank()){
            throw new BusinessException("请先登录");
        }
        return Long.valueOf(value);
    }

    public void logout(String token){
        stringRedisTemplate.delete(tokenPrefix+token);
    }

    /** Token 仍有效时返回当前用户；过期或不存在则抛「请先登录」 */
    public Map<String, Object> currentUser(Long userId) {
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("请先登录"));
        return Map.of(
                "userId", user.getId(),
                "nickname", user.getNickname()
        );
    }
}
