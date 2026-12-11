package com.jong.mikumikureservationbackend.vo.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 계정 (테이블 users)
 * 가입 요청(loginId, email, name, password만 읽음), 내 정보 응답, 타인 프로필 응답(loginId, email 제외), 매퍼 조회 결과에 같이 쓴다. [request] 표시가 붙은 필드는 컬럼이 아니다.
 */
@Schema(description = "계정. 가입 요청(loginId, email, name, password만 읽음), 내 정보 응답, 타인 프로필 응답(loginId, email 제외)에 같이 쓴다")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserVO {

    /** PK */
    @Schema(description = "계정 id", example = "1")
    private Long userId;

    /** 로그인 아이디 (영문, 숫자 4~30자, 대소문자 구분) */
    @Schema(description = "로그인 아이디 (영문, 숫자 4~30자, 대소문자 구분)", example = "user1234", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9]{4,30}$", message = "영문과 숫자 4~30자여야 합니다")
    private String loginId;

    /** 이메일 (소문자로 저장) */
    @Schema(description = "이메일 (소문자로 저장)", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Email
    @Size(max = 100)
    private String email;

    /** 닉네임 (한글 포함 20자 이하) */
    @Schema(description = "닉네임 (한글 포함 20자 이하)", example = "닉네임예시", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 20)
    private String name;

    /** 자기소개 (비어 있을 수 있음, 300자 이하) */
    @Schema(description = "자기소개 (비어 있을 수 있음, 300자 이하). 가입 때는 받지 않고 PATCH /api/auth/profile로 설정한다", example = "안녕하세요! 미쿠 덕후입니다 💙")
    private String biography;

    /** 권한 (USER 일반, ADMIN 관리자). DB에서만 지정하고 요청에서는 읽지 않는다 */
    @Schema(description = "권한 (USER 일반, ADMIN 관리자). 프론트는 ADMIN일 때 관리자 메뉴를 보여 준다. 실제 차단은 서버가 /api/admin/**에서 한다 (내 정보 응답에서만 나오고 타인 프로필에는 없다)", example = "USER", accessMode = Schema.AccessMode.READ_ONLY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String role;

    /** [post joined] 정상 글 수 (삭제, 탈퇴한 글 제외, 내 정보 조회와 타인 프로필 조회에서만 나간다) */
    @Schema(description = "쓴 글 수 (정상 상태만, GET /api/auth/me, GET /api/user/{userId} 응답에서만 나간다)", example = "12", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer postCount;

    /** [post_comment joined] 정상 댓글, 답글 수 (삭제, 탈퇴한 것과 삭제, 탈퇴한 글에 단 것 제외, 내 정보 조회와 타인 프로필 조회에서만 나간다) */
    @Schema(description = "쓴 답변(댓글, 답글) 수 (정상 상태이고 달린 글도 정상인 것만, GET /api/auth/me, GET /api/user/{userId} 응답에서만 나간다)", example = "34", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer commentCount;

    /** 비밀번호 해시(BCrypt). 응답과 요청 JSON에는 절대 나가거나 들어오지 않는다 */
    @JsonIgnore
    private String passwordHash;

    /** 가입일 */
    @Schema(description = "가입일시", example = "2026-10-12T21:30:00")
    private LocalDateTime createdAt;

    /** 수정일 */
    @Schema(description = "수정일시", example = "2026-10-12T21:30:00")
    private LocalDateTime updatedAt;

    /** [thumbnail_image joined] 프로필 썸네일 이미지 주소 (/uploads/ + file_path, 없으면 생략) */
    @Schema(description = "프로필 썸네일 이미지 주소 (/uploads/ + file_path, 없으면 생략) (내 정보 조회 응답에서만 나온다)")
    private String thumbnailUrl;

    /** [request] 가입 비밀번호 (평문, 8~20자). 요청에서만 읽고 응답에는 나가지 않는다 */
    @Schema(description = "가입 비밀번호 (평문, 8~20자). 요청에서만 읽고 응답에는 나가지 않는다", example = "password1234", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank
    @Size(min = 8, max = 20)
    private String password;
}
