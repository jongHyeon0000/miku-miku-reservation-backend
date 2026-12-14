package com.jong.mikumikureservationbackend.service.figure.impl;

import com.jong.mikumikureservationbackend.service.figure.FigureFormService;
import com.jong.mikumikureservationbackend.service.category.character.CharacterGroupService;
import com.jong.mikumikureservationbackend.service.category.maker.MakerGroupService;
import com.jong.mikumikureservationbackend.service.category.series.SeriesGroupService;
import com.jong.mikumikureservationbackend.service.category.shop.ShopGroupService;
import com.jong.mikumikureservationbackend.service.category.producttype.ProductTypeGroupService;
import com.jong.mikumikureservationbackend.vo.figure.response.FigureFormOptionsResponseVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FigureFormServiceImpl implements FigureFormService {

    private final ShopGroupService shopGroupService;
    private final ProductTypeGroupService productTypeGroupService;
    private final SeriesGroupService seriesGroupService;
    private final CharacterGroupService characterGroupService;
    private final MakerGroupService makerGroupService;

    @Override
    public FigureFormOptionsResponseVO getOptions(Long userId) {
        FigureFormOptionsResponseVO options = new FigureFormOptionsResponseVO();

        options.setShopGroups(shopGroupService.getTree(userId));
        options.setProductTypeGroups(productTypeGroupService.getTree(userId));
        options.setSeriesGroups(seriesGroupService.getTree(userId));
        options.setCharacterGroups(characterGroupService.getTree(userId));
        options.setMakerGroups(makerGroupService.getTree(userId));

        return options;
    }
}
