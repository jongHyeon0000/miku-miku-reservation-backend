package com.jong.mikumikureservationbackend.mapper.maker;

import com.jong.mikumikureservationbackend.vo.maker.MakerGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MakerGroupMapper {

    List<MakerGroupVO> selectAll(@Param("userId") Long userId);

    MakerGroupVO selectById(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    int insertDefault(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int delete(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int countUsage(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    int moveUsage(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId, @Param("fallbackId") Long fallbackId);
}
