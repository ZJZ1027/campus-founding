package com.example.demo.item;

import com.example.demo.common.ApiResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    /**
     * 第一版：用请求头 X-Token 传登录 token（简单好测）。
     * 第二周可改成 Authorization: Bearer xxx + 拦截器。
     */
    @PostMapping
    public ApiResult<ItemEntity> create(HttpServletRequest request,
                                        @Valid @RequestBody CreateItemRequest requestBody) {
        Long userId = (Long) request.getAttribute("userId");
        return ApiResult.ok(itemService.create(userId, requestBody));
    }

    @GetMapping
    public ApiResult<List<ItemEntity>> list(@RequestParam(required = false) String type,
                                            @RequestParam(required = false) String status) {
        return ApiResult.ok(itemService.list(type, status));
    }

    @GetMapping("/{id}")
    public ApiResult<ItemEntity> detail(@PathVariable Long id) {
        return ApiResult.ok(itemService.get(id));
    }
}
