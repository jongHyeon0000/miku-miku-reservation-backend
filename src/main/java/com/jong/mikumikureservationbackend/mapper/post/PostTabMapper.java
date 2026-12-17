package com.jong.mikumikureservationbackend.mapper.post;

import com.jong.mikumikureservationbackend.common.constant.PostTabCode;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 탭은 모든 사용자가 같이 쓰는 전역 데이터라 user_id 조건이 없다. 수정, 삭제는 관리자가 만든 탭(is_deletable = 1)만 된다 */
@Mapper
public interface PostTabMapper {

    List<PostTabVO> selectAll();

    List<PostTabVO> selectDeletable();

    PostTabVO selectById(@Param("postTabId") Long postTabId);

    PostTabVO selectDeletableById(@Param("postTabId") Long postTabId);

    Long selectIdByCode(@Param("code") PostTabCode code);

    int insert(@Param("name") String name);

    Long selectLastInsertId();

    int updateName(@Param("postTabId") Long postTabId, @Param("name") String name);

    List<Long> selectDeletableIds();

    int selectMaxFixedSortOrder();

    int updateSortOrder(@Param("postTabId") Long postTabId, @Param("sortOrder") int sortOrder);

    int delete(@Param("postTabId") Long postTabId);
}
