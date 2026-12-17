package com.jong.mikumikureservationbackend.mapper.template.maker;

import com.jong.mikumikureservationbackend.vo.template.maker.MakerGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MakerGroupMapper {

    List<MakerGroupVO> selectAll(@Param("userId") Long userId);

    MakerGroupVO selectById(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId);

    int moveUsage(@Param("userId") Long userId, @Param("makerGroupId") Long makerGroupId, @Param("fallbackId") Long fallbackId);
}
