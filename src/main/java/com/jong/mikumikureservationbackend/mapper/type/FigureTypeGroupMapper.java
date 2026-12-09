package com.jong.mikumikureservationbackend.mapper.type;

import com.jong.mikumikureservationbackend.vo.type.FigureTypeGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FigureTypeGroupMapper {

    List<FigureTypeGroupVO> selectAll(@Param("userId") Long userId);

    FigureTypeGroupVO selectById(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    int insertDefault(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int delete(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int countUsage(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    int moveUsage(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId, @Param("fallbackId") Long fallbackId);
}
