package com.jong.mikumikureservationbackend.service.category.series.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.category.series.SeriesGroupMapper;
import com.jong.mikumikureservationbackend.mapper.category.series.SeriesMapper;
import com.jong.mikumikureservationbackend.service.category.series.SeriesGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.series.SeriesGroupVO;
import com.jong.mikumikureservationbackend.vo.category.series.SeriesVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeriesGroupServiceImpl implements SeriesGroupService {

    private final SeriesGroupMapper seriesGroupMapper;
    private final SeriesMapper seriesMapper;

    @Override
    public List<SeriesGroupVO> getTree(Long userId) {
        List<SeriesGroupVO> parents = seriesGroupMapper.selectAll(userId);
        List<SeriesVO> children = seriesMapper.selectAll(userId);

        for (SeriesGroupVO parent : parents) {
            List<SeriesVO> own = new ArrayList<>();

            for (SeriesVO child : children) {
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
    public void delete(Long userId, Long seriesGroupId) {
        SeriesGroupVO parent = find(userId, seriesGroupId);

        if (parent.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = seriesGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        seriesGroupMapper.moveInsertFallback(userId, seriesGroupId, fallbackId);
        seriesGroupMapper.moveDeleteLinks(userId, seriesGroupId);

        seriesGroupMapper.delete(userId, seriesGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long seriesGroupId) {
        find(userId, seriesGroupId);

        return new UsageResponseVO(seriesGroupMapper.countUsage(userId, seriesGroupId));
    }

    private SeriesGroupVO find(Long userId, Long seriesGroupId) {
        SeriesGroupVO parent = seriesGroupMapper.selectById(userId, seriesGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
