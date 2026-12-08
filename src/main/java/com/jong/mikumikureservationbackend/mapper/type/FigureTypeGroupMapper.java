package com.jong.mikumikureservationbackend.mapper.type;

import com.jong.mikumikureservationbackend.vo.type.FigureTypeGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FigureTypeGroupMapper {

    List<FigureTypeGroupVO> selectAll(@Param("userId") Long userId);

    FigureTypeGroupVO selectById(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    FigureTypeGroupVO selectByName(@Param("userId") Long userId, @Param("name") String name);

    int insert(@Param("userId") Long userId, @Param("name") String name, @Param("description") String description);

    int delete(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int countUsage(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId);

    int moveUsage(@Param("userId") Long userId, @Param("figureTypeGroupId") Long figureTypeGroupId, @Param("fallbackId") Long fallbackId);
}
