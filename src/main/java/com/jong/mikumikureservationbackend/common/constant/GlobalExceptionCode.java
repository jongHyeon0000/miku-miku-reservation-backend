package com.jong.mikumikureservationbackend.common.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum GlobalExceptionCode {

    BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다"),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "대상을 찾을 수 없습니다"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 데이터 형식입니다"),
    PROTECTED_CATEGORY(HttpStatus.BAD_REQUEST, "기타는 삭제할 수 없습니다"),
    LAST_CHILD_CATEGORY(HttpStatus.BAD_REQUEST, "마지막 하위 항목은 삭제할 수 없습니다"),
    INVALID_STATUS_TRANSITION(HttpStatus.BAD_REQUEST, "허용되지 않는 상태 변경입니다"),
    FIXED_POST_TAB(HttpStatus.BAD_REQUEST, "고정 탭은 수정, 삭제할 수 없습니다"),
    POST_TAB_NOT_MOVABLE(HttpStatus.BAD_REQUEST, "공지, 템플릿 신청 탭은 다른 탭과 옮길 수 없습니다"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다"),
    DUPLICATE_ACCOUNT(HttpStatus.BAD_REQUEST, "이미 사용 중인 계정 정보입니다"),
    MAIL_SEND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "메일 발송에 실패했습니다"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다");

    private final HttpStatus status;
    private final String defaultMessage;
}
