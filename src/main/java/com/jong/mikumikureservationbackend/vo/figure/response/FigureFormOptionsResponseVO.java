package com.jong.mikumikureservationbackend.vo.figure.response;

import com.jong.mikumikureservationbackend.vo.genre.GenreCharacterGroupVO;
import com.jong.mikumikureservationbackend.vo.maker.MakerGroupVO;
import com.jong.mikumikureservationbackend.vo.series.SeriesGroupVO;
import com.jong.mikumikureservationbackend.vo.shop.ShopGroupVO;
import com.jong.mikumikureservationbackend.vo.type.FigureTypeGroupVO;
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

    @Schema(description = "판매처 채널 > 스토어")
    private List<ShopGroupVO> shops;
    @Schema(description = "종류 > 하위 종류")
    private List<FigureTypeGroupVO> types;
    @Schema(description = "시리즈 그룹 > 시리즈")
    private List<SeriesGroupVO> series;
    @Schema(description = "장르 > 캐릭터")
    private List<GenreCharacterGroupVO> genres;
    @Schema(description = "제조사 > 하위 제조사")
    private List<MakerGroupVO> makers;
}
