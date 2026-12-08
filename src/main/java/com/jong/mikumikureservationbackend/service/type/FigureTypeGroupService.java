package com.jong.mikumikureservationbackend.service.type;

import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.type.FigureTypeGroupVO;

import java.util.List;

public interface FigureTypeGroupService {

    List<FigureTypeGroupVO> getTree(Long userId);

    /* 쓰던 상품을 기본 항목(기타 > 기타)으로 옮긴 뒤 삭제한다. 하위는 DB에서 함께 삭제된다 */
    void delete(Long userId, Long figureTypeGroupId);

    UsageResponseVO getUsage(Long userId, Long figureTypeGroupId);
}
