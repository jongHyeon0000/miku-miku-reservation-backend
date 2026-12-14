package com.jong.mikumikureservationbackend.mapper.category.maker;

import com.jong.mikumikureservationbackend.vo.category.maker.MakerVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MakerMapper {

    List<MakerVO> selectAll(@Param("userId") Long userId);

    List<MakerVO> selectPage(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("offset") long offset, @Param("size") int size);

    long countAll(@Param("userId") Long userId, @Param("groupId") Long groupId);

    MakerVO selectById(@Param("userId") Long userId, @Param("makerId") Long makerId);

    int countByParent(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("makerId") Long makerId);

    Long selectDefaultId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("makerId") Long makerId);

    int moveUsage(@Param("userId") Long userId, @Param("makerId") Long makerId, @Param("fallbackId") Long fallbackId);

    List<MakerVO> selectByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int deleteByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int moveUsageByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("fallbackId") Long fallbackId);
}
