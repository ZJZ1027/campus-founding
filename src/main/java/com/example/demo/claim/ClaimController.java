package com.example.demo.claim;

import com.example.demo.common.ApiResult;
import com.example.demo.user.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;
    private final AuthService authService;

    public ClaimController(ClaimService claimService, AuthService authService) {
        this.claimService = claimService;
        this.authService = authService;
    }

    /** 前端：查看某物品下的认领列表 */
    @GetMapping
    public ApiResult<List<ClaimEntity>> listByItem(@RequestParam Long itemId) {
        return ApiResult.ok(claimService.listByItem(itemId));
    }

    @PostMapping
    public ApiResult<ClaimEntity> apply(HttpServletRequest request,
                                        @Valid @RequestBody CreateClaimRequest requestBody) {
        Long userId = (Long)request.getAttribute("userId");
        return ApiResult.ok(claimService.apply(userId, requestBody));
    }

    @PostMapping("/{id}/approve")
    public ApiResult<ClaimEntity> approve(HttpServletRequest request,
                                          @PathVariable Long id) {
        Long userId = (Long)request.getAttribute("userId");
        return ApiResult.ok(claimService.approve(userId, id));
    }

    @PostMapping("/{id}/reject")
    public ApiResult<ClaimEntity> reject(HttpServletRequest request,
                                         @PathVariable Long id) {
        Long userId = (Long)request.getAttribute("userId");
        return ApiResult.ok(claimService.reject(userId, id));
    }
}
