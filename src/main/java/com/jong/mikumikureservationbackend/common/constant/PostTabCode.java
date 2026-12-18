package com.jong.mikumikureservationbackend.common.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* 커뮤니티 고정 탭의 값(post_tab.code). 탭별 동작은 이 속성으로만 정하고 서비스에서 값을 비교하지 않는다 */
@Getter
@RequiredArgsConstructor
public enum PostTabCode {

    /** 일반. 탭을 지우면 그 탭의 글이 옮겨 오는 곳 */
    GENERAL(false, true, NotificationType.POST_COMMENT),
    /** 공지. 관리자만 작성 */
    NOTICE(true, false, NotificationType.POST_COMMENT),
    /** 템플릿 신청. 글쓰기 화면의 안내 문구는 프론트가 띄운다. 댓글 알림 문구가 다르다 */
    TEMPLATE_REQUEST(false, false, NotificationType.TEMPLATE_REQUEST_COMMENT);

    /** 관리자만 글을 쓸 수 있는지 */
    private final boolean adminOnly;

    /** 글 수정 때 이 탭으로 옮기거나 이 탭에서 옮길 수 있는지 */
    private final boolean movable;

    /** 이 탭 글에 최상위 댓글이 달릴 때 글쓴이에게 가는 알림 종류 */
    private final NotificationType commentNotificationType;

    /* 관리자가 만든 탭(code가 NULL)은 일반 탭과 같이 동작한다 */
    public static boolean adminOnly(PostTabCode code) {
        return code != null && code.adminOnly;
    }

    public static boolean movable(PostTabCode code) {
        return code == null || code.movable;
    }

    public static NotificationType commentNotificationType(PostTabCode code) {
        return code == null ? NotificationType.POST_COMMENT : code.commentNotificationType;
    }
}
