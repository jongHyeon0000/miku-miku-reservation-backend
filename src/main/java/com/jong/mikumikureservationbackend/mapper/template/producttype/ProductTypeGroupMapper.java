package com.jong.mikumikureservationbackend.mapper.template.producttype;

import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeGroupVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductTypeGroupMapper {

    List<ProductTypeGroupVO> selectAll(@Param("userId") Long userId);

    ProductTypeGroupVO selectById(@Param("userId") Long userId, @Param("productTypeGroupId") Long productTypeGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("productTypeGroupId") Long productTypeGroupId);

    Long selectDefaultChildId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("productTypeGroupId") Long productTypeGroupId);

    int moveUsage(@Param("userId") Long userId, @Param("productTypeGroupId") Long productTypeGroupId, @Param("fallbackId") Long fallbackId);
}
