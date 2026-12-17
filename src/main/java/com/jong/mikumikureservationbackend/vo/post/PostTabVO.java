package com.jong.mikumikureservationbackend.vo.post;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.jong.mikumikureservationbackend.common.constant.PostTabCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 커뮤니티 탭 (테이블 post_tab)
 * 요청, 응답, 매퍼 조회 결과에 같이 쓴다. [request](요청 전용), [response](응답 전용) 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "커뮤니티 탭. 요청, 응답에 같이 쓴다")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PostTabVO {

    /** PK */
    @Schema(description = "탭 id", example = "1")
    private Long postTabId;

    /** 고정 탭의 값: GENERAL 일반, NOTICE 공지, TEMPLATE_REQUEST 템플릿 신청. 관리자가 만든 탭은 NULL */
    @Schema(description = "고정 탭의 값 (GENERAL 일반, NOTICE 공지, TEMPLATE_REQUEST 템플릿 신청). 관리자가 만든 탭은 생략. 요청 본문에 보내도 읽지 않는다", example = "TEMPLATE_REQUEST")
    private PostTabCode code;

    /** 탭 이름 */
    @Schema(description = "탭 이름 (50자 이하)", example = "굿즈 후기", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 50)
    private String name;

    /** 관리자가 수정, 삭제할 수 있는지 (0 고정 탭, 1 관리자가 만든 탭) */
    @Schema(description = "관리자가 수정, 삭제할 수 있는지", hidden = true)
    private Boolean isDeletable;

    /** 탭 순서 (작을수록 앞). 고정 탭 1 공지, 2 일반, 3 템플릿 신청. 관리자가 만든 탭은 앱이 정한다 */
    @Schema(description = "탭 순서 (작을수록 앞, 목록은 이 순서). 요청 본문에 보내도 읽지 않는다(추가는 맨 뒤, 순서 변경은 PUT /api/admin/post-tab/order)", example = "4")
    private Integer sortOrder;

    /** 생성일 */
    @Schema(description = "생성일시 (관리자 탭 관리 응답에만 나온다)", example = "2026-12-17T10:00:00")
    private LocalDateTime createdAt;

    /** 수정일 */
    @Schema(description = "수정일시 (관리자 탭 관리 응답에만 나온다)", example = "2026-12-17T10:00:00")
    private LocalDateTime updatedAt;

    /** [request] 순서 변경: 관리자가 만든 탭 id 전부를 바꾼 순서대로 */
    @Schema(description = "순서 변경 요청 전용. 관리자가 만든 탭 id 전부를 바꾼 순서대로 (PUT /api/admin/post-tab/order)", example = "[9, 7, 8]")
    private List<Long> postTabIds;

    /** [response] 지금 사용자가 이 탭에 글을 쓸 수 있는지 */
    @Schema(description = "지금 사용자가 이 탭에 글을 쓸 수 있는지 (공지는 관리자만 true). 탭 목록에만 나온다", example = "true")
    private Boolean writable;

    /** [response] 글 수정 때 이 탭으로 옮기거나 이 탭에서 옮길 수 있는지 */
    @Schema(description = "글 수정 때 이 탭으로 옮기거나 이 탭에서 옮길 수 있는지 (공지, 템플릿 신청은 false). 탭 목록에만 나온다", example = "true")
    private Boolean movable;
}
