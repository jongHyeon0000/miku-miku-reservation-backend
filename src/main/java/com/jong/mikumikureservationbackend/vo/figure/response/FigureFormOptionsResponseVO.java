package com.jong.mikumikureservationbackend.vo.figure.response;

import com.jong.mikumikureservationbackend.vo.template.character.CharacterGroupVO;
import com.jong.mikumikureservationbackend.vo.template.maker.MakerGroupVO;
import com.jong.mikumikureservationbackend.vo.template.series.SeriesGroupVO;
import com.jong.mikumikureservationbackend.vo.template.shop.ShopGroupVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeGroupVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Schema(description = "상품 등록, 수정 폼의 선택지 묶음 (5개 축)")
@Getter
@Setter
@NoArgsConstructor
public class FigureFormOptionsResponseVO {

    @Schema(description = "판매처 그룹 > 판매처")
    private List<ShopGroupVO> shopGroups;
    @Schema(description = "종류 그룹 > 종류")
    private List<ProductTypeGroupVO> productTypeGroups;
    @Schema(description = "시리즈 그룹 > 시리즈")
    private List<SeriesGroupVO> seriesGroups;
    @Schema(description = "장르 > 캐릭터")
    private List<CharacterGroupVO> characterGroups;
    @Schema(description = "제조사 그룹 > 제조사")
    private List<MakerGroupVO> makerGroups;
}
