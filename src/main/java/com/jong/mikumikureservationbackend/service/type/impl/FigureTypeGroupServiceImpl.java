package com.jong.mikumikureservationbackend.service.type.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.type.FigureTypeGroupMapper;
import com.jong.mikumikureservationbackend.mapper.type.FigureTypeMapper;
import com.jong.mikumikureservationbackend.service.type.FigureTypeGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.type.FigureTypeGroupVO;
import com.jong.mikumikureservationbackend.vo.type.FigureTypeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FigureTypeGroupServiceImpl implements FigureTypeGroupService {

    private final FigureTypeGroupMapper figureTypeGroupMapper;
    private final FigureTypeMapper figureTypeMapper;

    @Override
    public List<FigureTypeGroupVO> getTree(Long userId) {
        List<FigureTypeGroupVO> parents = figureTypeGroupMapper.selectAll(userId);
        List<FigureTypeVO> children = figureTypeMapper.selectAll(userId);

        for (FigureTypeGroupVO parent : parents) {
            List<FigureTypeVO> own = new ArrayList<>();

            for (FigureTypeVO child : children) {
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
    public void delete(Long userId, Long figureTypeGroupId) {
        FigureTypeGroupVO parent = find(userId, figureTypeGroupId);

        if (Boolean.TRUE.equals(parent.getIsDefault())) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = figureTypeGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        figureTypeGroupMapper.moveUsage(userId, figureTypeGroupId, fallbackId);

        figureTypeGroupMapper.delete(userId, figureTypeGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long figureTypeGroupId) {
        find(userId, figureTypeGroupId);

        return new UsageResponseVO(figureTypeGroupMapper.countUsage(userId, figureTypeGroupId));
    }

    private FigureTypeGroupVO find(Long userId, Long figureTypeGroupId) {
        FigureTypeGroupVO parent = figureTypeGroupMapper.selectById(userId, figureTypeGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
