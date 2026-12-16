package com.jong.mikumikureservationbackend.vo.template;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 템플릿 항목 가져오기 요청 본문.
 * [request] 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "템플릿 항목 가져오기 요청 본문")
@Getter
@Setter
@NoArgsConstructor
public class TemplateImportItemsRequestVO {

    /** [request] 종류별 가져올 항목 묶음 */
    @Schema(description = "종류별 가져올 항목 묶음. 1개 이상", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<TemplateImportItemVO> items;
}
