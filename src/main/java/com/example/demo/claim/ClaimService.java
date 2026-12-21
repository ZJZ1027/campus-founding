package com.example.demo.claim;

import com.example.demo.common.BusinessException;
import com.example.demo.item.ItemEntity;
import com.example.demo.item.ItemRepository;
import com.example.demo.item.ItemService;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 认领申请与确认。
 *
 * <p>状态机：
 * <pre>
 * item:  OPEN → CLAIMED（仅在 approve 成功时）
 * claim: PENDING → APPROVED | REJECTED
 * </pre>
 *
 * <p>事务灵魂在 {@link #approve}：同一事务内完成
 * 「本单通过 + 物品已领 + 其它待审拒绝」，任一步失败全部回滚。
 */
@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final ItemService itemService;

    public ClaimService(ClaimRepository claimRepository,
                        ItemRepository itemRepository,
                        ItemService itemService) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.itemService = itemService;
    }

    /** 按物品查看认领列表（供前端使用） */
    public List<ClaimEntity> listByItem(Long itemId) {
        return claimRepository.findByItemIdOrderByIdDesc(itemId);
    }

    /**
     * 发起认领：物品须存在且 OPEN；不能认领自己发布的；新建 PENDING。
     */
    @Transactional
    public ClaimEntity apply(Long claimantId, CreateClaimRequest request) {
        ItemEntity item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new BusinessException("物品不存在"));
        if (!"OPEN".equals(item.getStatus())) {
            throw new BusinessException("物品不可认领: " + item.getStatus());
        }
        if (item.getUserId().equals(claimantId)) {
            throw new BusinessException("不能认领自己发布的物品");
        }

        ClaimEntity claim = new ClaimEntity();
        claim.setItemId(request.getItemId());
        claim.setClaimantId(claimantId);
        claim.setMessage(request.getMessage());
        claim.setStatus("PENDING");
        claim.setCreatedAt(LocalDateTime.now());
        return claimRepository.save(claim);
    }

    /**
     * 确认认领（本项目最重要方法，必须 @Transactional）：
     * <ol>
     *   <li>claim 须为 PENDING</li>
     *   <li>操作者须为物品发布者</li>
     *   <li>item 须仍为 OPEN</li>
     *   <li>本 claim → APPROVED；item → CLAIMED</li>
     *   <li>同 item 下其它 PENDING → REJECTED</li>
     * </ol>
     * 任一步抛异常 → 事务回滚，不会出现「物品已 CLAIMED 但本单仍 PENDING」的半成品。
     */
    @Transactional
    public ClaimEntity approve(Long operatorUserId, Long claimId) {
        if (claimId == null || operatorUserId == null) {
            throw new BusinessException("claimId 或 operatorUserId 为空");
        }

        ClaimEntity claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new BusinessException("认领不存在"));
        if (!"PENDING".equals(claim.getStatus())) {
            throw new BusinessException("只能确认待审核的认领");
        }

        ItemEntity item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new BusinessException("物品不存在"));
        if (!item.getUserId().equals(operatorUserId)) {
            throw new BusinessException("仅物品发布者可确认认领");
        }
        if (!"OPEN".equals(item.getStatus())) {
            throw new BusinessException("物品已不可认领: " + item.getStatus());
        }
        item.setStatus("CLAIMED");
        try{
            itemRepository.save(item);
        }catch(ObjectOptimisticLockingFailureException e){
            throw new BusinessException("确认失败:物品状态已变更，请刷新");
        }
        claim.setStatus("APPROVED");
        claimRepository.save(claim);

        // 此时本单已是 APPROVED，不会被下面查 PENDING 扫到
        List<ClaimEntity> others = claimRepository.findByItemIdAndStatus(item.getId(), "PENDING");
        for (ClaimEntity other : others) {
            other.setStatus("REJECTED");
            claimRepository.save(other);
        }
        // 物品已变为 CLAIMED，删掉详情缓存，下次读取回源 MySQL
        itemService.evictDetail(item.getId());
        return claim;
    }

    /** 仅发布者可拒绝；claim → REJECTED（不改 item 状态） */
    @Transactional
    public ClaimEntity reject(Long operatorUserId, Long claimId) {
        ClaimEntity claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new BusinessException("认领不存在"));
        if (!"PENDING".equals(claim.getStatus())) {
            throw new BusinessException("只能拒绝待审核的认领");
        }

        ItemEntity item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new BusinessException("物品不存在"));
        if (!item.getUserId().equals(operatorUserId)) {
            throw new BusinessException("仅物品发布者可拒绝认领");
        }

        claim.setStatus("REJECTED");
        return claimRepository.save(claim);
    }
}
