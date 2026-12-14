package com.jong.mikumikureservationbackend.service.category.character.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.category.character.CharacterGroupMapper;
import com.jong.mikumikureservationbackend.mapper.category.character.CharacterMapper;
import com.jong.mikumikureservationbackend.service.category.character.CharacterGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterGroupVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CharacterGroupServiceImpl implements CharacterGroupService {

    private final CharacterGroupMapper characterGroupMapper;
    private final CharacterMapper characterMapper;

    @Override
    public List<CharacterGroupVO> getTree(Long userId) {
        List<CharacterGroupVO> parents = characterGroupMapper.selectAll(userId);
        List<CharacterVO> children = characterMapper.selectAll(userId);

        for (CharacterGroupVO parent : parents) {
            List<CharacterVO> own = new ArrayList<>();

            for (CharacterVO child : children) {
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
    public void delete(Long userId, Long characterGroupId) {
        CharacterGroupVO parent = find(userId, characterGroupId);

        if (parent.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = characterGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        characterGroupMapper.moveInsertFallback(userId, characterGroupId, fallbackId);
        characterGroupMapper.moveDeleteLinks(userId, characterGroupId);

        characterGroupMapper.delete(userId, characterGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long characterGroupId) {
        find(userId, characterGroupId);

        return new UsageResponseVO(characterGroupMapper.countUsage(userId, characterGroupId));
    }

    private CharacterGroupVO find(Long userId, Long characterGroupId) {
        CharacterGroupVO parent = characterGroupMapper.selectById(userId, characterGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
