package com.jong.mikumikureservationbackend.mapper.template.producttype;

import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductTypeMapper {

    List<ProductTypeVO> selectAll(@Param("userId") Long userId);

    List<ProductTypeVO> selectPage(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("offset") long offset, @Param("size") int size);

    long countAll(@Param("userId") Long userId, @Param("groupId") Long groupId);

    ProductTypeVO selectById(@Param("userId") Long userId, @Param("productTypeId") Long productTypeId);

    int countByParent(@Param("userId") Long userId, @Param("productTypeGroupId") Long productTypeGroupId);

    int insertDefault(@Param("userId") Long userId);

    int delete(@Param("userId") Long userId, @Param("productTypeId") Long productTypeId);

    Long selectDefaultId(@Param("userId") Long userId);

    int countUsage(@Param("userId") Long userId, @Param("productTypeId") Long productTypeId);

    int moveUsage(@Param("userId") Long userId, @Param("productTypeId") Long productTypeId, @Param("fallbackId") Long fallbackId);

    List<ProductTypeVO> selectByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int deleteByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int moveUsageByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("fallbackId") Long fallbackId);
}
