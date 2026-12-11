package com.jong.mikumikureservationbackend.service.maker.impl;

import com.jong.mikumikureservationbackend.common.constant.CategoryConstant;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.maker.MakerGroupMapper;
import com.jong.mikumikureservationbackend.mapper.maker.MakerMapper;
import com.jong.mikumikureservationbackend.service.maker.MakerGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.maker.MakerGroupVO;
import com.jong.mikumikureservationbackend.vo.maker.MakerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MakerGroupServiceImpl implements MakerGroupService {

    private final MakerGroupMapper makerGroupMapper;
    private final MakerMapper makerMapper;

    @Override
    public List<MakerGroupVO> getTree(Long userId) {
        List<MakerGroupVO> parents = makerGroupMapper.selectAll(userId);
        List<MakerVO> children = makerMapper.selectAll(userId);

        // 아무 카테고리에도 해당되지 않는 미분류(기타)는 항상 맨 뒤로 보낸다(안정 정렬이라 나머지는 생성 순 유지)
        parents.sort(Comparator.comparing(p -> CategoryConstant.DEFAULT_NAME.equals(p.getName())));
        children.sort(Comparator.comparing(c -> CategoryConstant.DEFAULT_NAME.equals(c.getName())));

        for (MakerGroupVO parent : parents) {
            List<MakerVO> own = new ArrayList<>();

            for (MakerVO child : children) {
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
    public void delete(Long userId, Long makerGroupId) {
        MakerGroupVO parent = find(userId, makerGroupId);

        if (CategoryConstant.DEFAULT_NAME.equals(parent.getName())) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = makerGroupMapper.selectDefaultChildId(userId, CategoryConstant.DEFAULT_NAME);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        makerGroupMapper.moveUsage(userId, makerGroupId, fallbackId);

        makerGroupMapper.delete(userId, makerGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long makerGroupId) {
        find(userId, makerGroupId);

        return new UsageResponseVO(makerGroupMapper.countUsage(userId, makerGroupId));
    }

    private MakerGroupVO find(Long userId, Long makerGroupId) {
        MakerGroupVO parent = makerGroupMapper.selectById(userId, makerGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
