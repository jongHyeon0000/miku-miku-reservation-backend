package com.jong.mikumikureservationbackend.service.template.producttype;

import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeVO;

import java.util.List;

public interface ProductTypeService {

    PageResponseVO<ProductTypeVO> getPage(Long userId, Long groupId, int page, int size);

    /* 쓰던 상품을 기본 항목(기타 > 기타)으로 옮긴 뒤 삭제한다 */
    void delete(Long userId, Long productTypeId);

    UsageResponseVO getUsage(Long userId, Long productTypeId);

    /* 하나라도 없으면 전체를 되돌린다. 쓰던 상품을 기본 항목(기타 > 기타)으로 옮긴 뒤 삭제한다 */
    void deleteAll(Long userId, List<Long> productTypeIds);
}
