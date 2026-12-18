package com.jong.mikumikureservationbackend.service.notification;

import com.jong.mikumikureservationbackend.common.constant.FigureStatus;
import com.jong.mikumikureservationbackend.common.constant.NotificationType;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationResponseVO;

import java.time.LocalDate;
import java.util.List;

public interface NotificationService {

    int getUnreadCount(Long userId);

    /* 최신 99개 (읽은 것과 안 읽은 것 모두) */
    List<NotificationResponseVO> getRecent(Long userId);

    void read(Long userId, Long notificationId);

    void readAll(Long userId);

    /* 답글 멘션. 받는 사람이 없거나 자기 자신이면 만들지 않는다 */
    void createCommentMention(Long receiverId, Long senderId, Long postId, Long postCommentId);

    /* 내 글에 달린 최상위 댓글(종류는 POST_COMMENT, TEMPLATE_REQUEST_COMMENT). 자기 글에 단 댓글이면 만들지 않는다 */
    void createPostComment(Long receiverId, Long senderId, Long postId, Long postCommentId, NotificationType type);

    void createBudgetPeriod(Long userId, Long budgetPeriodId);

    /* 오늘이 baseDate의 단계 날(60, 30, 14, 7, 1일 전)이면 마감 알림 1개를 만든다. 상태는 미구매 또는 예약완료 */
    void createDeadlineIfStageToday(Long userId, Long figureId, String figureName, FigureStatus status, LocalDate baseDate);

    /* 마감 스케줄러: 오늘이 단계 날인 상품 모두에 마감 알림을 만든다 */
    void createTodayDeadlines();
}
