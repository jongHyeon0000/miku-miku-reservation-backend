package com.jong.mikumikureservationbackend.mapper.template;

import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 형태 템플릿에 든 마스터 항목(형태 상위, 하위)을 내 목록(user_figure_type_group_map, user_figure_type_map)에 연결한다 */
@Mapper
public interface TemplateFigureTypeMapper {

    int selectAddCount(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectSkipped(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectAdded(@Param("userId") Long userId, @Param("templateId") Long templateId);

    int insertGroups(@Param("userId") Long userId, @Param("templateId") Long templateId);

    int insertDefaultItems(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("defaultName") String defaultName);

    int insertItems(@Param("userId") Long userId, @Param("templateId") Long templateId);
}
