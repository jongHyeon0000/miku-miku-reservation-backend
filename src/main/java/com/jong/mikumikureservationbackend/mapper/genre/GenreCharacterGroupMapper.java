package com.jong.mikumikureservationbackend.mapper.genre;

import com.jong.mikumikureservationbackend.vo.genre.GenreCharacterGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GenreCharacterGroupMapper {

    List<GenreCharacterGroupVO> selectAll(@Param("userId") Long userId);

    GenreCharacterGroupVO selectById(@Param("userId") Long userId, @Param("genreCharacterGroupId") Long genreCharacterGroupId);

    int insertDefault(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int delete(@Param("userId") Long userId, @Param("genreCharacterGroupId") Long genreCharacterGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int countUsage(@Param("userId") Long userId, @Param("genreCharacterGroupId") Long genreCharacterGroupId);

    int moveInsertFallback(@Param("userId") Long userId, @Param("genreCharacterGroupId") Long genreCharacterGroupId, @Param("fallbackId") Long fallbackId);

    int moveDeleteLinks(@Param("userId") Long userId, @Param("genreCharacterGroupId") Long genreCharacterGroupId);
}
