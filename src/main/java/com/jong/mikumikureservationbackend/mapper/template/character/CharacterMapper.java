package com.jong.mikumikureservationbackend.mapper.template.character;

import com.jong.mikumikureservationbackend.vo.template.character.CharacterVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CharacterMapper {

    List<CharacterVO> selectAll(@Param("userId") Long userId);

    List<CharacterVO> selectPage(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("offset") long offset, @Param("size") int size);

    long countAll(@Param("userId") Long userId, @Param("groupId") Long groupId);

    CharacterVO selectById(@Param("userId") Long userId, @Param("characterId") Long characterId);

    int countByParent(@Param("userId") Long userId, @Param("characterGroupId") Long characterGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("characterId") Long characterId);

    Long selectDefaultId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("characterId") Long characterId);

    int moveInsertFallback(@Param("userId") Long userId, @Param("characterId") Long characterId, @Param("fallbackId") Long fallbackId);

    int moveDeleteLinks(@Param("userId") Long userId, @Param("characterId") Long characterId);

    List<CharacterVO> selectByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int deleteByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int moveInsertFallbackByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("fallbackId") Long fallbackId);

    int moveDeleteLinksByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);
}
