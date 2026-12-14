package com.jong.mikumikureservationbackend.vo.category.character;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 장르 (테이블 category_character_group)
 * 요청, 응답, 매퍼 조회 결과에 같이 쓴다. [테이블명 joined](조인한 테이블), [request](요청 전용), [response](응답 전용) 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "장르(상위). 요청, 응답에 같이 쓴다. 응답에는 하위 캐릭터 목록(children)이 중첩된다")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CharacterGroupVO {

    /** PK (쿼리에서 character_group_id AS id) */
    @Schema(description = "장르 id", example = "1")
    private Long id;

    /** 소유 계정 */
    @Schema(description = "소유 계정 id. 요청 본문에 보내도 읽지 않는다", example = "1")
    private Long userId;

    /** 장르명 (보컬로이드, 바키 등) */
    @Schema(description = "장르명 (보컬로이드, 바키 등)", example = "보컬로이드", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 기본 항목(기타) 여부 */
    @Schema(description = "기본 항목(기타) 여부. true면 삭제할 수 없고 목록 맨 뒤에 온다 (조회 응답에서만 나온다)", example = "false")
    private Boolean isDefault;

    /** 설명 (일반 텍스트) */
    @Schema(description = "설명 (일반 텍스트)", example = "자유롭게 적는 설명")
    private String description;

    /** 생성일 */
    @Schema(description = "생성일시", example = "2026-10-12T21:30:00")
    private LocalDateTime createdAt;

    /** 수정일 */
    @Schema(description = "수정일시", example = "2026-10-12T21:30:00")
    private LocalDateTime updatedAt;

    /** [response] 하위 캐릭터 목록 */
    @Schema(description = "하위 캐릭터 목록 (응답에서만 나온다)")
    private List<CharacterVO> children;

    /** [thumbnail_image joined] 썸네일 이미지 주소 (/uploads/ + file_path, 없으면 응답에서 빠진다) */
    @Schema(description = "썸네일 이미지 주소 (/uploads/ + file_path, 없으면 응답에서 빠진다) (조회 응답에서만 나온다)")
    private String thumbnailUrl;
}
