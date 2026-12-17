package com.jong.mikumikureservationbackend.service.template.shop.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.template.shop.ShopGroupMapper;
import com.jong.mikumikureservationbackend.mapper.template.shop.ShopMapper;
import com.jong.mikumikureservationbackend.service.template.shop.ShopGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.shop.ShopGroupVO;
import com.jong.mikumikureservationbackend.vo.template.shop.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopGroupServiceImpl implements ShopGroupService {

    private final ShopGroupMapper shopGroupMapper;
    private final ShopMapper shopMapper;

    @Override
    public List<ShopGroupVO> getTree(Long userId) {
        List<ShopGroupVO> parents = shopGroupMapper.selectAll(userId);
        List<ShopVO> children = shopMapper.selectAll(userId);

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

        if (parent.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = shopGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        shopGroupMapper.moveUsage(userId, shopGroupId, fallbackId);

        shopGroupMapper.delete(userId, shopGroupId);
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
