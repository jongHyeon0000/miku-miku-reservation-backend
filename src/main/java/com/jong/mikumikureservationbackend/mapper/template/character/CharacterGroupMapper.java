package com.jong.mikumikureservationbackend.mapper.template.character;

import com.jong.mikumikureservationbackend.vo.template.character.CharacterGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CharacterGroupMapper {

    List<CharacterGroupVO> selectAll(@Param("userId") Long userId);

    CharacterGroupVO selectById(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId);

    int moveInsertFallback(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId, @Param("fallbackId") Long fallbackId);

    int moveDeleteLinks(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId);
}
