package com.jong.mikumikureservationbackend.service.post.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.PostTabCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.post.PostMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostTabMapper;
import com.jong.mikumikureservationbackend.service.post.PostTabService;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostTabServiceImpl implements PostTabService {

    private final PostTabMapper postTabMapper;
    private final PostMapper postMapper;

    @Override
    public List<PostTabVO> getList(boolean admin) {
        List<PostTabVO> tabs = postTabMapper.selectAll();

        for (PostTabVO tab : tabs) {
            tab.setWritable(admin || !PostTabCode.adminOnly(tab.getCode()));
            tab.setMovable(PostTabCode.movable(tab.getCode()));
        }

        return tabs;
    }

    @Override
    public List<PostTabVO> getDeletableList() {
        return postTabMapper.selectDeletable();
    }

    @Override
    @Transactional
    public PostTabVO create(PostTabVO request) {
        postTabMapper.insert(request.getName().trim());

        return postTabMapper.selectDeletableById(postTabMapper.selectLastInsertId());
    }

    @Override
    @Transactional
    public PostTabVO update(Long postTabId, PostTabVO request) {
        checkDeletable(postTabId);

        postTabMapper.updateName(postTabId, request.getName().trim());

        return postTabMapper.selectDeletableById(postTabId);
    }

    @Override
    @Transactional
    public void delete(Long postTabId) {
        checkDeletable(postTabId);

        postMapper.moveTab(postTabId, postTabMapper.selectIdByCode(PostTabCode.GENERAL));
        postTabMapper.delete(postTabId);
    }

    @Override
    @Transactional
    public List<PostTabVO> updateOrder(List<Long> postTabIds) {
        if (postTabIds == null || postTabIds.size() != new HashSet<>(postTabIds).size()
                || !new HashSet<>(postTabIds).equals(new HashSet<>(postTabMapper.selectDeletableIds()))) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "postTabIds: 관리자가 만든 탭 id를 빠짐없이 한 번씩 보내 주세요");
        }

        int sortOrder = postTabMapper.selectMaxFixedSortOrder();

        for (Long postTabId : postTabIds) {
            sortOrder++;
            postTabMapper.updateSortOrder(postTabId, sortOrder);
        }

        return postTabMapper.selectDeletable();
    }

    /* 없는 탭 404, 고정 탭 400 */
    private void checkDeletable(Long postTabId) {
        PostTabVO tab = postTabMapper.selectById(postTabId);

        if (tab == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }
        if (!tab.getIsDeletable()) {
            throw new BusinessException(GlobalExceptionCode.FIXED_POST_TAB);
        }
    }
}
