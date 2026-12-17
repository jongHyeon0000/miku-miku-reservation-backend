package com.jong.mikumikureservationbackend.service.template.producttype.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.template.producttype.ProductTypeGroupMapper;
import com.jong.mikumikureservationbackend.mapper.template.producttype.ProductTypeMapper;
import com.jong.mikumikureservationbackend.service.template.producttype.ProductTypeGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeGroupVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductTypeGroupServiceImpl implements ProductTypeGroupService {

    private final ProductTypeGroupMapper productTypeGroupMapper;
    private final ProductTypeMapper productTypeMapper;

    @Override
    public List<ProductTypeGroupVO> getTree(Long userId) {
        List<ProductTypeGroupVO> parents = productTypeGroupMapper.selectAll(userId);
        List<ProductTypeVO> children = productTypeMapper.selectAll(userId);

        for (ProductTypeGroupVO parent : parents) {
            List<ProductTypeVO> own = new ArrayList<>();

            for (ProductTypeVO child : children) {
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
    public void delete(Long userId, Long productTypeGroupId) {
        ProductTypeGroupVO parent = find(userId, productTypeGroupId);

        if (parent.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = productTypeGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        productTypeGroupMapper.moveUsage(userId, productTypeGroupId, fallbackId);

        productTypeGroupMapper.delete(userId, productTypeGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long productTypeGroupId) {
        find(userId, productTypeGroupId);

        return new UsageResponseVO(productTypeGroupMapper.countUsage(userId, productTypeGroupId));
    }

    private ProductTypeGroupVO find(Long userId, Long productTypeGroupId) {
        ProductTypeGroupVO parent = productTypeGroupMapper.selectById(userId, productTypeGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
