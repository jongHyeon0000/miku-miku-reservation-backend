package com.jong.mikumikureservationbackend.service.shop.impl;

import com.jong.mikumikureservationbackend.common.constant.CategoryConstant;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.ThumbnailTarget;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.shop.ShopGroupMapper;
import com.jong.mikumikureservationbackend.mapper.shop.ShopMapper;
import com.jong.mikumikureservationbackend.service.shop.ShopGroupService;
import com.jong.mikumikureservationbackend.service.thumbnail.ThumbnailImageService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.shop.ShopGroupVO;
import com.jong.mikumikureservationbackend.vo.shop.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopGroupServiceImpl implements ShopGroupService {

    private final ShopGroupMapper shopGroupMapper;
    private final ShopMapper shopMapper;
    private final ThumbnailImageService thumbnailImageService;

    @Override
    public List<ShopGroupVO> getTree(Long userId) {
        List<ShopGroupVO> parents = shopGroupMapper.selectAll(userId);
        List<ShopVO> children = shopMapper.selectAll(userId);

        // 아무 카테고리에도 해당되지 않는 미분류(기타)는 항상 맨 뒤로 보낸다(안정 정렬이라 나머지는 생성 순 유지)
        parents.sort(Comparator.comparing(p -> CategoryConstant.DEFAULT_NAME.equals(p.getName())));
        children.sort(Comparator.comparing(c -> CategoryConstant.DEFAULT_NAME.equals(c.getName())));

        for (ShopGroupVO parent : parents) {
            List<ShopVO> own = new ArrayList<>();

            for (ShopVO child : children) {
                if (parent.getId().equals(child.getGroupId())) {
                    own.add(child);
                }
            }

            parent.setChildren(own);
        }

        return parents;
    }

    @Override
    @Transactional
    public void delete(Long userId, Long shopGroupId) {
        ShopGroupVO parent = find(userId, shopGroupId);

        if (CategoryConstant.DEFAULT_NAME.equals(parent.getName())) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = shopGroupMapper.selectDefaultChildId(userId, CategoryConstant.DEFAULT_NAME);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        shopGroupMapper.moveUsage(userId, shopGroupId, fallbackId);

        List<Long> childIds = shopMapper.selectIdsByParent(userId, shopGroupId);   // 상위를 지우면 하위도 CASCADE로 지워지므로 미리 모아 둔다

        shopGroupMapper.delete(userId, shopGroupId);
        thumbnailImageService.deleteByTargets(userId, ThumbnailTarget.SHOP_GROUP, Collections.singletonList(shopGroupId));
        thumbnailImageService.deleteByTargets(userId, ThumbnailTarget.SHOP, childIds);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long shopGroupId) {
        find(userId, shopGroupId);

        return new UsageResponseVO(shopGroupMapper.countUsage(userId, shopGroupId));
    }

    private ShopGroupVO find(Long userId, Long shopGroupId) {
        ShopGroupVO parent = shopGroupMapper.selectById(userId, shopGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
