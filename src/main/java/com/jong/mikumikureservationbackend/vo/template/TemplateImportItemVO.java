package com.jong.mikumikureservationbackend.vo.template;

import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 템플릿 항목 가져오기 요청의 종류 한 묶음.
 * [request] 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "템플릿 항목 가져오기 요청의 종류 한 묶음")
@Getter
@Setter
@NoArgsConstructor
public class TemplateImportItemVO {

    /** [request] 템플릿 종류 */
    @Schema(description = "템플릿 종류", example = "CHARACTER", requiredMode = Schema.RequiredMode.REQUIRED)
    private TemplateType templateType;

    /** [request] 가져올 항목(템플릿 하위)의 id 목록 */
    @Schema(description = "가져올 항목(템플릿 하위)의 id 목록(미리보기 items[].id). 1개 이상", example = "[31]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> ids;
}
