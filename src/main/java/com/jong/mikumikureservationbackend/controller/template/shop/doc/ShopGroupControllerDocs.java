package com.jong.mikumikureservationbackend.controller.template.shop.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.shop.ShopGroupVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/* ShopGroupController의 Swagger 설명 전용 인터페이스. 로직은 ShopGroupController에만 둔다 */
@Tag(name = "판매처 상위", description = "판매처 상위 분류(예: 네이버 스토어). 추가, 수정 API는 없고 템플릿 가져오기로만 들어온다.")
public interface ShopGroupControllerDocs {

    @Operation(
            summary = "판매처 상위 목록 조회, 하위 판매처 하위 중첩 (예: 네이버 스토어)",
            description = "응답: id, userId, name, isDefault, description, thumbnailUrl(없으면 생략), createdAt, updatedAt, children(판매처 하위 목록: id, userId, groupId, name, isDefault, description, url(없으면 생략), thumbnailUrl(없으면 생략), createdAt, updatedAt). 상위, 하위 모두 isDefault가 true인 항목(기타)은 목록 맨 뒤")
    ApiResponse<List<ShopGroupVO>> getTree();

    @Operation(
            summary = "판매처 상위 삭제, 하위도 함께 삭제되고 쓰던 상품은 '기타 > 기타'로 이동 (예: 네이버 스토어)",
            description = "응답: 성공 시 data 없음")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공 시 data 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "기본 항목(isDefault: true) 삭제 불가"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "대상 없음")
    })
    ApiResponse<Void> delete(
            @Parameter(description = "삭제할 판매처 상위 id", example = "1") Long shopGroupId);

    @Operation(
            summary = "판매처 상위 삭제 전 영향 상품 수 조회 (예: 네이버 스토어)",
            description = "응답: count: 이 판매처 상위의 하위를 쓰는 상품 수")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "count: 이 판매처 상위의 하위를 쓰는 상품 수"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "대상 없음")
    })
    ApiResponse<UsageResponseVO> getUsage(
            @Parameter(description = "조회할 판매처 상위 id", example = "1") Long shopGroupId);
}
