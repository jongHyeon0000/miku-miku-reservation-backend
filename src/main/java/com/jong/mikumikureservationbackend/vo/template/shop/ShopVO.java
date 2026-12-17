package com.jong.mikumikureservationbackend.vo.template.shop;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 판매처 하위 (테이블 template_shop)
 * 요청, 응답, 매퍼 조회 결과에 같이 쓴다. [테이블명 joined](조인한 테이블), [request](요청 전용), [response](응답 전용) 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "판매처 하위. 요청, 응답에 같이 쓴다")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShopVO {

    /** PK (쿼리에서 shop_id AS id) */
    @Schema(description = "판매처 하위 id", example = "1")
    private Long id;

    /** 소유 계정 */
    @Schema(description = "소유 계정 id. 요청 본문에 보내도 읽지 않는다", example = "1")
    private Long userId;

    /** 상위 판매처 (shop_group_id AS group_id) */
    @Schema(description = "상위 판매처", example = "1")
    private Long groupId;

    /** 판매처명 (굿스마일 pw, 코믹스아트 등) */
    @Schema(description = "판매처명 (굿스마일 pw, 코믹스아트 등)", example = "굿스마일 pw", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 기본 항목(상위의 기타) 여부 */
    @Schema(description = "기본 항목(상위의 기타) 여부. true면 삭제할 수 없고 목록 맨 뒤에 온다 (조회 응답에서만 나온다)", example = "false")
    private Boolean isDefault;

    /** 설명 (일반 텍스트) */
    @Schema(description = "설명 (일반 텍스트)", example = "자유롭게 적는 설명")
    private String description;

    /** 판매처 바로가기 주소 */
    @Schema(description = "판매처 바로가기 주소 (2000자 이하, 없으면 응답에서 빠진다)", example = "https://www.goodsmile.com")
    private String url;

    /** 생성일 */
    @Schema(description = "생성일시", example = "2026-10-12T21:30:00")
    private LocalDateTime createdAt;

    /** 수정일 */
    @Schema(description = "수정일시", example = "2026-10-12T21:30:00")
    private LocalDateTime updatedAt;

    /** [template_shop_group joined] 상위 판매처명 */
    @Schema(description = "상위 판매처명 (상품 응답의 분류 정보에서만 나온다)")
    private String groupName;

    /** [thumbnail_image joined] 썸네일 이미지 주소 (/uploads/ + file_path, 없으면 응답에서 빠진다) */
    @Schema(description = "썸네일 이미지 주소 (/uploads/ + file_path, 없으면 응답에서 빠진다) (조회 응답에서만 나온다)")
    private String thumbnailUrl;
}
