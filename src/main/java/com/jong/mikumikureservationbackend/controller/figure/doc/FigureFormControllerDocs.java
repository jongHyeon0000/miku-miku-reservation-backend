package com.jong.mikumikureservationbackend.controller.figure.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.figure.response.FigureFormOptionsResponseVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/* FigureFormController의 Swagger 설명 전용 인터페이스. 로직은 FigureFormController에만 둔다 */
@Tag(name = "상품 폼 선택지", description = "상품 등록, 수정 화면에서 쓰는 분류 선택지 묶음")
public interface FigureFormControllerDocs {

    @Operation(
            summary = "상품 등록, 수정 폼의 선택지 5개 축을 한 번에 조회 (예: 판매처, 종류, 시리즈, 장르·캐릭터, 제조사)",
            description = "폼 하나를 열 때 5번 요청하지 않도록 한 번에 돌려준다. 등록 폼은 이 1요청, 수정 폼은 상세 조회와 이 요청 2요청이다.\n\n"
                    + "| 키 | 내용 |\n"
                    + "|---|---|\n"
                    + "| `shops` | 판매처 채널 > 스토어 |\n"
                    + "| `types` | 종류 > 하위 종류 |\n"
                    + "| `series` | 시리즈 그룹 > 시리즈 |\n"
                    + "| `genres` | 장르 > 캐릭터 |\n"
                    + "| `makers` | 제조사 > 하위 제조사 |\n\n"
                    + "상위, 하위 모두 `isDefault`가 있다. `기타 > 기타`는 isDefault인 상위 안의 isDefault인 하위다. isDefault인 항목은 각 목록 맨 뒤에 온다.")
    ApiResponse<FigureFormOptionsResponseVO> getOptions();
}
