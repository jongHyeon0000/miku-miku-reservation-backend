package com.jong.mikumikureservationbackend.controller.template.producttype.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeGroupVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/* ProductTypeGroupController의 Swagger 설명 전용 인터페이스. 로직은 ProductTypeGroupController에만 둔다 */
@Tag(name = "종류", description = "종류 상위 분류(예: 스케일, 넨도로이드). 추가, 수정 API는 없고 템플릿 가져오기로만 들어온다.")
public interface ProductTypeGroupControllerDocs {

    @Operation(
            summary = "종류 목록 조회, 하위 종류 중첩 (예: 스케일, 넨도로이드)",
            description = "응답: id, userId, name, isDefault, description, thumbnailUrl(없으면 생략), createdAt, updatedAt, children(종류 하위 목록: id, userId, groupId, name, isDefault, description, thumbnailUrl(없으면 생략), createdAt, updatedAt). 상위, 하위 모두 isDefault가 true인 항목(기타)은 목록 맨 뒤")
    ApiResponse<List<ProductTypeGroupVO>> getTree();

    @Operation(
            summary = "종류 삭제, 하위도 함께 삭제되고 쓰던 상품은 '기타 > 기타'로 이동 (예: 스케일, 넨도로이드)",
            description = "응답: 성공 시 data 없음")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공 시 data 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "기본 항목(isDefault: true) 삭제 불가"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "대상 없음")
    })
    ApiResponse<Void> delete(
            @Parameter(description = "삭제할 종류 id", example = "1") Long productTypeGroupId);

    @Operation(
            summary = "종류 삭제 전 영향 상품 수 조회 (예: 스케일, 넨도로이드)",
            description = "응답: count: 이 종류의 하위를 쓰는 상품 수")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "count: 이 종류의 하위를 쓰는 상품 수"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "대상 없음")
    })
    ApiResponse<UsageResponseVO> getUsage(
            @Parameter(description = "조회할 종류 id", example = "1") Long productTypeGroupId);
}
