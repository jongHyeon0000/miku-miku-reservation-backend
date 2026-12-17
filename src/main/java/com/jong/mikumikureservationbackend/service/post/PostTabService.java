package com.jong.mikumikureservationbackend.service.post;

import com.jong.mikumikureservationbackend.vo.post.PostTabVO;

import java.util.List;

public interface PostTabService {

    /* 탭 전체(sort_order 순). writable, movable은 지금 사용자 기준으로 채운다 */
    List<PostTabVO> getList(boolean admin);

    /* 관리자 탭 관리 목록: 관리자가 만든 탭만 */
    List<PostTabVO> getDeletableList();

    /* 맨 뒤 순서로 넣는다 */
    PostTabVO create(PostTabVO request);

    /* 이름만 바꾼다(순서는 그대로). 고정 탭 400, 없는 탭 404 */
    PostTabVO update(Long postTabId, PostTabVO request);

    /* 그 탭의 글을 일반 탭으로 옮긴 뒤 지운다(글의 updated_at은 바꾸지 않음). 고정 탭 400, 없는 탭 404 */
    void delete(Long postTabId);

    /* 관리자가 만든 탭 id 전부를 받은 순서대로 고정 탭 뒤부터 다시 매긴다. 빠지거나 중복, 고정 탭, 없는 id가 섞이면 400 */
    List<PostTabVO> updateOrder(List<Long> postTabIds);
}
