package com.example.demo.item;

import com.example.demo.common.BusinessException;
import com.example.demo.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 【手敲】发布 / 查询物品。
 */
@Service
@SuppressWarnings("unused") // repository 留给你在手敲方法里使用
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    /** 【手敲】校验 type 只能是 LOST/FOUND，写入 userId，status=OPEN */
    public ItemEntity create(Long userId, CreateItemRequest request) {
        if(!"LOST".equals(request.getType()) && !"FOUND".equals(request.getType())){
            throw new BusinessException("type 只能是 LOST/FOUND");
        }
        ItemEntity item=new ItemEntity();
        item.setUserId(userId);
        item.setType(request.getType());
        item.setTitle(request.getTitle());
        item.setDescription(request.getDescription());
        item.setLocation(request.getLocation());
        item.setStatus("OPEN");
        item.setCreatedAt(LocalDateTime.now());
        itemRepository.save(item);
        return item;
    }

    /** 【手敲】按 type、status 可选筛选；都空则 findAll */
    public List<ItemEntity> list(String type, String status) {
        if(type==null && status==null){
            return itemRepository.findAll();
        }
        if(type!=null && status!=null){
            return itemRepository.findByTypeAndStatus(type,status);
        }
        if(type==null && status!=null){
            return itemRepository.findByStatus(status);
        }
        if(type!=null && status==null){
            return itemRepository.findByType(type);
        }
        return null;
    }

    /** 【手敲】详情；不存在抛 ResourceNotFoundException */
    public ItemEntity get(Long id) {
        if(itemRepository.existsById(id)) {
            return itemRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("物品不存在"));
        }
        throw new ResourceNotFoundException("物品不存在");
    }
}
