package com.jong.mikumikureservationbackend.service.post;

import com.jong.mikumikureservationbackend.common.constant.PostSearchType;
import com.jong.mikumikureservationbackend.vo.post.PostPageResponseVO;
import com.jong.mikumikureservationbackend.vo.post.PostVO;

import java.util.List;

public interface PostService {

    /* 최신순 목록(본문 제외). 삭제, 탈퇴한 글은 내용 없이 자리만 남긴다. keyword나 authorId가 있으면 정상 글만 검색한다(searchType이 없으면 제목+내용, authorId는 user id 완전 일치). postTabId가 있으면 그 탭 글만. 강조 게시글은 highlights로 따로 주고 items에서 뺀다(keyword, authorId가 있으면 highlights는 빈 배열이고 items에 그대로 둔다) */
    PostPageResponseVO getPage(Long userId, Long authorId, Long postTabId, PostSearchType searchType, String keyword, int page, int size);

    /* 그 사용자의 정상 글 최근 size개(최신순, 본문 제외). 없거나 탈퇴한 사용자는 빈 목록 */
    List<PostVO> getRecentByUser(Long userId, Long targetUserId, int size);

    /* 상세. 호출마다 조회수가 1 오르고 응답은 오른 뒤 값이다. 삭제, 탈퇴한 글은 404 */
    PostVO getDetail(Long userId, Long postId);

    /* 없는 탭 404, 관리자만 쓰는 탭(공지)에 관리자가 아니면 403 */
    PostVO create(Long userId, boolean admin, PostVO request);

    /* 본인 글만(남의 글 403, 없거나 삭제, 탈퇴한 글 404). 탭을 바꿀 수 있지만 옮길 수 없는 탭(공지, 템플릿 신청)으로, 또는 그 탭에서 옮기면 400 */
    PostVO update(Long userId, Long postId, PostVO request);

    /* 행을 지우지 않고 본인 글은 DELETED, 관리자가 지운 남의 글은 ADMIN_DELETED로 바꾼다. 관리자가 아니면 남의 글 403 */
    void delete(Long userId, boolean admin, Long postId);

    /* 관리자만(아니면 403). 남의 글도 된다. highlight 없으면 400, 없거나 삭제, 탈퇴한 글 404. 바뀐 글(상세 모양)을 돌려준다 */
    PostVO updateHighlight(Long userId, boolean admin, Long postId, Boolean highlight);

    /* 탈퇴 직전에 호출: 이 사용자의 정상 글을 WITHDRAWN으로 바꾼다 */
    void withdrawByUser(Long userId);
}
