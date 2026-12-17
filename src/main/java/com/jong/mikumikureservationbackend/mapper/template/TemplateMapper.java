package com.jong.mikumikureservationbackend.mapper.template;

import com.jong.mikumikureservationbackend.common.constant.TemplateSearchType;
import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import com.jong.mikumikureservationbackend.vo.template.TemplateMatchedItemVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TemplateMapper {

    List<TemplateVO> selectAll(@Param("templateType") TemplateType templateType, @Param("searchType") TemplateSearchType searchType, @Param("keyword") String keyword);

    List<TemplateMatchedItemVO> selectMatchedItems(@Param("keyword") String keyword);

    TemplateVO selectById(@Param("templateType") TemplateType templateType, @Param("templateId") Long templateId);

    List<TemplateVO> selectAllItemCounts();
}
