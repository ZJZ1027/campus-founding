package com.example.demo.item;

import com.example.demo.common.BusinessException;
import com.example.demo.common.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 【手敲】发布 / 查询物品。
 * 详情走 Redis 旁路缓存：读先查缓存；写库后删缓存；缓存带短 TTL。
 */
@Service
public class ItemService {

    private static final String DETAIL_KEY_PREFIX = "item:detail:";

    private final ItemRepository itemRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration itemDetailTtl;

    public ItemService(ItemRepository itemRepository,
                       StringRedisTemplate stringRedisTemplate,
                       ObjectMapper objectMapper,
                       @Value("${app.cache.item-detail-ttl:2m}") Duration itemDetailTtl) {
        this.itemRepository = itemRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.itemDetailTtl = itemDetailTtl;
    }

    /** 【手敲】校验 type 只能是 LOST/FOUND，写入 userId，status=OPEN */
    public ItemEntity create(Long userId, CreateItemRequest request) {
        if (!"LOST".equals(request.getType()) && !"FOUND".equals(request.getType())) {
            throw new BusinessException("type 只能是 LOST/FOUND");
        }
        ItemEntity item = new ItemEntity();
        item.setUserId(userId);
        item.setType(request.getType());
        item.setTitle(request.getTitle());
        item.setDescription(request.getDescription());
        item.setLocation(request.getLocation());
        item.setStatus("OPEN");
        item.setCreatedAt(LocalDateTime.now());
        return itemRepository.save(item);
    }

    /** 【手敲】按 type、status 可选筛选；都空则 findAll */
    public List<ItemEntity> list(String type, String status) {
        if (type == null && status == null) {
            return itemRepository.findAll();
        }
        if (type != null && status != null) {
            return itemRepository.findByTypeAndStatus(type, status);
        }
        if (type == null) {
            return itemRepository.findByStatus(status);
        }
        return itemRepository.findByType(type);
    }

    /**
     * 详情：先 Redis，未命中再 MySQL，回填短 TTL 缓存。
     */
    public ItemEntity get(Long id) {
        String key = DETAIL_KEY_PREFIX + id;
        String cached = stringRedisTemplate.opsForValue().get(key);
        if (cached != null && !cached.isBlank()) {
            try {
                return objectMapper.readValue(cached, ItemEntity.class);
            } catch (Exception e) {
                // 缓存坏了就删掉，回源数据库
                stringRedisTemplate.delete(key);
            }
        }

        ItemEntity item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("物品不存在"));
        try {
            String json = objectMapper.writeValueAsString(item);
            stringRedisTemplate.opsForValue().set(key, json, itemDetailTtl);
        } catch (Exception e) {
            // 缓存写失败不影响主流程，仍返回数据库结果
        }
        return item;
    }

    /** 物品状态变更后删详情缓存，避免读到旧数据 */
    public void evictDetail(Long id) {
        if (id != null) {
            stringRedisTemplate.delete(DETAIL_KEY_PREFIX + id);
        }
    }
}
