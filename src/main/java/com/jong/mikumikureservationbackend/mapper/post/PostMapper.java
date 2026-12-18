package com.jong.mikumikureservationbackend.mapper.post;

import com.jong.mikumikureservationbackend.common.constant.PostSearchType;
import com.jong.mikumikureservationbackend.vo.post.PostVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 커뮤니티는 모든 사용자가 조회하므로 조회에는 user_id 조건이 없다(userId는 mine 계산용). 수정과 삭제는 서비스가 소유자를 확인한 뒤 user_id 조건으로 한 번 더 막는다 */
@Mapper
public interface PostMapper {

    /* keyword, authorId가 모두 null이면 검색 없이 전체. postTabId가 있으면 그 탭 글만 */
    List<PostVO> selectPage(@Param("userId") Long userId, @Param("authorId") Long authorId, @Param("postTabId") Long postTabId,
                            @Param("searchType") PostSearchType searchType, @Param("keyword") String keyword,
                            @Param("offset") long offset, @Param("size") int size);

    long countAll(@Param("authorId") Long authorId, @Param("postTabId") Long postTabId,
                  @Param("searchType") PostSearchType searchType, @Param("keyword") String keyword);

    List<PostVO> selectRecentByUser(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId,
                                    @Param("size") int size);

    PostVO selectById(@Param("userId") Long userId, @Param("postId") Long postId);

    List<PostVO> selectHighlights(@Param("userId") Long userId);

    int updateHighlight(@Param("postId") Long postId, @Param("highlight") boolean highlight);

    PostVO selectOwnerAndStatus(@Param("postId") Long postId);

    int insert(@Param("userId") Long userId, @Param("postTabId") Long postTabId,
               @Param("title") String title, @Param("content") String content);

    Long selectLastInsertId();

    int increaseViewCount(@Param("postId") Long postId);

    int update(@Param("userId") Long userId, @Param("postId") Long postId, @Param("postTabId") Long postTabId,
               @Param("title") String title, @Param("content") String content);

    int softDelete(@Param("userId") Long userId, @Param("postId") Long postId);

    int adminDelete(@Param("postId") Long postId);

    int withdrawByUser(@Param("userId") Long userId);

    /* 탭 삭제 직전에 그 탭의 글을 다른 탭으로 옮긴다(updated_at은 바꾸지 않음) */
    int moveTab(@Param("fromPostTabId") Long fromPostTabId, @Param("toPostTabId") Long toPostTabId);
}
