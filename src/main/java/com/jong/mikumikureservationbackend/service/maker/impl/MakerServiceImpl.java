package com.jong.mikumikureservationbackend.service.maker.impl;

import com.jong.mikumikureservationbackend.common.constant.CategoryConstant;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.maker.MakerGroupMapper;
import com.jong.mikumikureservationbackend.mapper.maker.MakerMapper;
import com.jong.mikumikureservationbackend.service.maker.MakerService;
import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.maker.MakerVO;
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
public class MakerServiceImpl implements MakerService {

    private final MakerMapper makerMapper;
    private final MakerGroupMapper makerGroupMapper;

    @Override
    public PageResponseVO<MakerVO> getPage(Long userId, Long groupId, int page, int size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "page, size는 1 이상이어야 합니다");
        }

        long offset = (long) (page - 1) * size;
        long totalCount = makerMapper.countAll(userId, groupId);
        List<MakerVO> items = makerMapper.selectPage(userId, groupId, CategoryConstant.DEFAULT_NAME, offset, size);

        return new PageResponseVO<>(items, page, size, totalCount);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long makerId) {
        MakerVO child = find(userId, makerId);

        if (CategoryConstant.DEFAULT_NAME.equals(child.getName())) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }
        if (makerMapper.countByParent(userId, child.getGroupId()) <= 1) {
            throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
        }

        Long fallbackId = makerMapper.selectDefaultId(userId, CategoryConstant.DEFAULT_NAME);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        makerMapper.moveUsage(userId, makerId, fallbackId);
        makerMapper.delete(userId, makerId);
    }

    @Override
    @Transactional
    public void deleteAll(Long userId, List<Long> makerIds) {
        List<Long> distinctIds = distinct(makerIds);

        if (distinctIds.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "삭제할 제조사 id가 필요합니다");
        }

        List<MakerVO> items = makerMapper.selectByIds(userId, distinctIds);

        if (items.size() != distinctIds.size()) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        Map<Long, Integer> selectedCounts = new HashMap<>();

        for (MakerVO item : items) {
            if (CategoryConstant.DEFAULT_NAME.equals(item.getName())) {
                throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
            }
            selectedCounts.merge(item.getGroupId(), 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : selectedCounts.entrySet()) {
            if (makerMapper.countByParent(userId, entry.getKey()) - entry.getValue() <= 0) {
                throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
            }
        }

        Long fallbackId = makerMapper.selectDefaultId(userId, CategoryConstant.DEFAULT_NAME);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        makerMapper.moveUsageByIds(userId, distinctIds, fallbackId);
        makerMapper.deleteByIds(userId, distinctIds);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long makerId) {
        find(userId, makerId);

        return new UsageResponseVO(makerMapper.countUsage(userId, makerId));
    }

    private List<Long> distinct(List<Long> makerIds) {
        if (makerIds == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(new LinkedHashSet<>(makerIds));
    }

    private MakerVO find(Long userId, Long makerId) {
        MakerVO child = makerMapper.selectById(userId, makerId);

        if (child == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return child;
    }
}
