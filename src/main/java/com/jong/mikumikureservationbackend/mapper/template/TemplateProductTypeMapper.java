package com.jong.mikumikureservationbackend.mapper.template;

import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 종류 템플릿에 든 마스터 항목(종류 상위, 하위)을 내 목록(category_user_product_type_group_map, category_user_product_type_map)에 연결한다 */
@Mapper
public interface TemplateProductTypeMapper {

    int selectAddCount(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    List<TemplateSkippedItemVO> selectSkipped(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    List<TemplateSkippedItemVO> selectAdded(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    int insertGroups(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    int insertDefaultItems(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    int selectTemplateItemCount(@Param("templateId") Long templateId, @Param("ids") List<Long> ids);

    int insertItems(@Param("userId") Long userId, @Param("templateId") Long templateId, @Param("ids") List<Long> ids);
}
