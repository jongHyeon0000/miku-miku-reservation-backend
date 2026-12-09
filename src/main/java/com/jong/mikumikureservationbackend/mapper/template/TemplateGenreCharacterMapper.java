package com.jong.mikumikureservationbackend.mapper.template;

import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 장르/캐릭터 템플릿에 든 마스터 항목(장르, 캐릭터)을 내 목록(user_genre_character_group_map, user_genre_character_map)에 연결한다 */
@Mapper
public interface TemplateGenreCharacterMapper {

    int selectAddCount(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectSkipped(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectAdded(@Param("userId") Long userId, @Param("templateId") Long templateId);

    int insertGroups(@Param("userId") Long userId, @Param("templateId") Long templateId);

    int insertDefaultItems(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("defaultName") String defaultName);

    int insertItems(@Param("userId") Long userId, @Param("templateId") Long templateId);
}
