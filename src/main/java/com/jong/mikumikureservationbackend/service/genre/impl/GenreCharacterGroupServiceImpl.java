package com.jong.mikumikureservationbackend.service.genre.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.genre.GenreCharacterGroupMapper;
import com.jong.mikumikureservationbackend.mapper.genre.GenreCharacterMapper;
import com.jong.mikumikureservationbackend.service.genre.GenreCharacterGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.genre.GenreCharacterGroupVO;
import com.jong.mikumikureservationbackend.vo.genre.GenreCharacterVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GenreCharacterGroupServiceImpl implements GenreCharacterGroupService {

    private final GenreCharacterGroupMapper genreCharacterGroupMapper;
    private final GenreCharacterMapper genreCharacterMapper;

    @Override
    public List<GenreCharacterGroupVO> getTree(Long userId) {
        List<GenreCharacterGroupVO> parents = genreCharacterGroupMapper.selectAll(userId);
        List<GenreCharacterVO> children = genreCharacterMapper.selectAll(userId);

        for (GenreCharacterGroupVO parent : parents) {
            List<GenreCharacterVO> own = new ArrayList<>();

            for (GenreCharacterVO child : children) {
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
    public void delete(Long userId, Long genreCharacterGroupId) {
        GenreCharacterGroupVO parent = find(userId, genreCharacterGroupId);

        if (Boolean.TRUE.equals(parent.getIsDefault())) {
            throw new BusinessException(GlobalExceptionCode.PROTECTED_CATEGORY);
        }

        Long fallbackId = genreCharacterGroupMapper.selectDefaultChildId(userId);

        if (fallbackId == null) {
            throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        genreCharacterGroupMapper.moveInsertFallback(userId, genreCharacterGroupId, fallbackId);
        genreCharacterGroupMapper.moveDeleteLinks(userId, genreCharacterGroupId);

        genreCharacterGroupMapper.delete(userId, genreCharacterGroupId);
    }

    @Override
    public UsageResponseVO getUsage(Long userId, Long genreCharacterGroupId) {
        find(userId, genreCharacterGroupId);

        return new UsageResponseVO(genreCharacterGroupMapper.countUsage(userId, genreCharacterGroupId));
    }

    private GenreCharacterGroupVO find(Long userId, Long genreCharacterGroupId) {
        GenreCharacterGroupVO parent = genreCharacterGroupMapper.selectById(userId, genreCharacterGroupId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return parent;
    }
}
