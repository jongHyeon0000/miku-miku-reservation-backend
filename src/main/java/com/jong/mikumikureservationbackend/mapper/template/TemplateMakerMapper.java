package com.jong.mikumikureservationbackend.mapper.template;

import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 제조사 템플릿에 든 마스터 제조사를 내 목록(user_maker_map)에 연결한다 */
@Mapper
public interface TemplateMakerMapper {

    int selectAddCount(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectSkipped(@Param("userId") Long userId, @Param("templateId") Long templateId);

    List<TemplateSkippedItemVO> selectAdded(@Param("userId") Long userId, @Param("templateId") Long templateId);

    int insertItems(@Param("userId") Long userId, @Param("templateId") Long templateId);
}
