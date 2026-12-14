package com.jong.mikumikureservationbackend.service.category.character.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.category.character.CharacterGroupMapper;
import com.jong.mikumikureservationbackend.mapper.category.character.CharacterMapper;
import com.jong.mikumikureservationbackend.service.category.character.CharacterService;
import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterVO;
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
public class CharacterServiceImpl implements CharacterService {

    private final CharacterMapper characterMapper;
    private final CharacterGroupMapper characterGroupMapper;

    @Override
    public PageResponseVO<CharacterVO> getPage(Long userId, Long groupId, int page, int size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "page, size는 1 이상이어야 합니다");
        }

        long offset = (long) (page - 1) * size;
        long totalCount = characterMapper.countAll(userId, groupId);
        List<CharacterVO> items = characterMapper.selectPage(userId, groupId, offset, size);

        return new PageResponseVO<>(items, page, size, totalCount);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long characterId) {
        CharacterVO child = find(userId, characterId);

        if (child.getIsDefault()) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }
        if (characterMapper.countByParent(userId, child.getGroupId()) <= 1) {
            throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
        }

        Long fallbackId = characterMapper.selectDefaultId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        characterMapper.moveInsertFallback(userId, characterId, fallbackId);
        characterMapper.moveDeleteLinks(userId, characterId);
        characterMapper.delete(userId, characterId);
    }

    @Override
    @Transactional
    public void deleteAll(Long userId, List<Long> characterIds) {
        List<Long> distinctIds = distinct(characterIds);

        if (distinctIds.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "삭제할 캐릭터 id가 필요합니다");
        }

        List<CharacterVO> items = characterMapper.selectByIds(userId, distinctIds);

        if (items.size() != distinctIds.size()) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        Map<Long, Integer> selectedCounts = new HashMap<>();

        for (CharacterVO item : items) {
            if (item.getIsDefault()) {
                throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
            }
            selectedCounts.merge(item.getGroupId(), 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : selectedCounts.entrySet()) {
            if (characterMapper.countByParent(userId, entry.getKey()) - entry.getValue() <= 0) {
                throw new BusinessException(GlobalExceptionCode.LAST_CHILD_CATEGORY);
            }
        }

        Long fallbackId = characterMapper.selectDefaultId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        characterMapper.moveInsertFallbackByIds(userId, distinctIds, fallbackId);
        characterMapper.moveDeleteLinksByIds(userId, distinctIds);
        characterMapper.deleteByIds(userId, distinctIds);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long characterId) {
        find(userId, characterId);

        return new UsageResponseVO(characterMapper.countUsage(userId, characterId));
    }

    private List<Long> distinct(List<Long> characterIds) {
        if (characterIds == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(new LinkedHashSet<>(characterIds));
    }

    private CharacterVO find(Long userId, Long characterId) {
        CharacterVO child = characterMapper.selectById(userId, characterId);

        if (child == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return child;
    }
}
