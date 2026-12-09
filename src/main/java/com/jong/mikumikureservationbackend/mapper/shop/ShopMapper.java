package com.jong.mikumikureservationbackend.mapper.shop;

import com.jong.mikumikureservationbackend.vo.shop.ShopVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ShopMapper {

    List<ShopVO> selectAll(@Param("userId") Long userId);

    List<ShopVO> selectPage(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("defaultName") String defaultName, @Param("offset") long offset, @Param("size") int size);

    long countAll(@Param("userId") Long userId, @Param("groupId") Long groupId);

    ShopVO selectById(@Param("userId") Long userId, @Param("shopId") Long shopId);

    int countByParent(@Param("userId") Long userId, @Param("shopGroupId") Long shopGroupId);

    int insertDefault(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int delete(@Param("userId") Long userId, @Param("shopId") Long shopId);

    Long selectDefaultId(@Param("userId") Long userId, @Param("defaultName") String defaultName);

    int countUsage(@Param("userId") Long userId, @Param("shopId") Long shopId);

    int moveUsage(@Param("userId") Long userId, @Param("shopId") Long shopId, @Param("fallbackId") Long fallbackId);

    List<ShopVO> selectByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int deleteByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int moveUsageByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("fallbackId") Long fallbackId);
}
