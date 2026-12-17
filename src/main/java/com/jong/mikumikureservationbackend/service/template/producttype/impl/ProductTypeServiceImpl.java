package com.jong.mikumikureservationbackend.service.template.producttype.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.template.producttype.ProductTypeGroupMapper;
import com.jong.mikumikureservationbackend.mapper.template.producttype.ProductTypeMapper;
import com.jong.mikumikureservationbackend.service.template.producttype.ProductTypeService;
import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductTypeServiceImpl implements ProductTypeService {

    private final ProductTypeMapper productTypeMapper;
    private final ProductTypeGroupMapper productTypeGroupMapper;

    @Override
    public PageResponseVO<ProductTypeVO> getPage(Long userId, Long groupId, int page, int size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "page, size는 1 이상이어야 합니다");
        }

        long offset = (long) (page - 1) * size;
        long totalCount = productTypeMapper.countAll(userId, groupId);
        List<ProductTypeVO> items = productTypeMapper.selectPage(userId, groupId, offset, size);

        return new PageResponseVO<>(items, page, size, totalCount);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long productTypeId) {
        ProductTypeVO child = find(userId, productTypeId);

        if (child.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }
        if (productTypeMapper.countByParent(userId, child.getGroupId()) <= 1) {
            throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
        }

        Long fallbackId = productTypeMapper.selectDefaultId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        productTypeMapper.moveUsage(userId, productTypeId, fallbackId);
        productTypeMapper.delete(userId, productTypeId);
    }

    @Override
    @Transactional
    public void deleteAll(Long userId, List<Long> productTypeIds) {
        List<Long> distinctIds = distinct(productTypeIds);

        if (distinctIds.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "삭제할 종류 id가 필요합니다");
        }

        List<ProductTypeVO> items = productTypeMapper.selectByIds(userId, distinctIds);

        if (items.size() != distinctIds.size()) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        Map<Long, Integer> selectedCounts = new HashMap<>();

        for (ProductTypeVO item : items) {
            if (item.getIsDefault()) {
                throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
            }
            selectedCounts.merge(item.getGroupId(), 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : selectedCounts.entrySet()) {
            if (productTypeMapper.countByParent(userId, entry.getKey()) - entry.getValue() <= 0) {
                throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
            }
        }

        Long fallbackId = productTypeMapper.selectDefaultId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        productTypeMapper.moveUsageByIds(userId, distinctIds, fallbackId);
        productTypeMapper.deleteByIds(userId, distinctIds);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long productTypeId) {
        find(userId, productTypeId);

        return new UsageResponseVO(productTypeMapper.countUsage(userId, productTypeId));
    }

    private List<Long> distinct(List<Long> productTypeIds) {
        if (productTypeIds == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(new LinkedHashSet<>(productTypeIds));
    }

    private ProductTypeVO find(Long userId, Long productTypeId) {
        ProductTypeVO child = productTypeMapper.selectById(userId, productTypeId);

        if (child == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return child;
    }
}
