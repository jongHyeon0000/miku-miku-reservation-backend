package com.jong.mikumikureservationbackend.common.constant;

/* 알림 종류. 값마다 쓰는 자식 테이블이 정해져 있고, 프론트는 이 값으로 문구를 고른다 (DB CHECK와 같은 목록) */
public enum NotificationType {

    /** 미구매 상품의 예약마감일 단계 (notification_figure) */
    DEADLINE_UNPURCHASED,
    /** 예약완료 상품의 잔금 기한 단계 (notification_figure) */
    DEADLINE_RESERVED,
    /** 나를 멘션한 답글 (notification_comment) */
    COMMENT_MENTION,
    /** 내 글에 달린 최상위 댓글 (notification_comment) */
    POST_COMMENT,
    /** 내 템플릿 신청 글에 달린 최상위 댓글 (notification_comment) */
    TEMPLATE_REQUEST_COMMENT,
    /** 새 예산 기간 (notification_budget) */
    BUDGET_PERIOD
}
