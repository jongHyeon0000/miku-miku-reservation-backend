package com.jong.mikumikureservationbackend.service.notification.impl;

import com.jong.mikumikureservationbackend.common.constant.FigureStatus;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.NotificationType;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.notification.NotificationMapper;
import com.jong.mikumikureservationbackend.service.notification.NotificationService;
import com.jong.mikumikureservationbackend.vo.notification.NotificationDeadlineTargetVO;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationResponseVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    /* 목록에 내려 주는 최신 알림 수 */
    private static final int RECENT_SIZE = 99;

    /* 마감 알림 단계: 기준일의 며칠 전 (한 달 = 30일, 두 달 = 60일. 프론트 깜빡임, 임박 모달과 같은 날수 기준) */
    private static final List<Integer> STAGE_DAYS = Arrays.asList(60, 30, 14, 7, 1);

    private final NotificationMapper notificationMapper;

    @Override
    public int getUnreadCount(Long userId) {
        return notificationMapper.countUnread(userId);
    }

    @Override
    public List<NotificationResponseVO> getRecent(Long userId) {
        return notificationMapper.selectRecent(userId, RECENT_SIZE);
    }

    @Override
    @Transactional
    public void read(Long userId, Long notificationId) {
        if (notificationMapper.updateRead(userId, notificationId) == 0) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }
    }

    @Override
    @Transactional
    public void readAll(Long userId) {
        notificationMapper.updateReadAll(userId);
    }

    @Override
    @Transactional
    public void createCommentMention(Long receiverId, Long senderId, Long postId, Long postCommentId) {
        if (receiverId == null || receiverId.equals(senderId)) {
            return;
        }

        Long notificationId = insert(receiverId, NotificationType.COMMENT_MENTION, "/community/" + postId);

        notificationMapper.insertComment(notificationId, postCommentId);
    }

    @Override
    @Transactional
    public void createPostComment(Long receiverId, Long senderId, Long postId, Long postCommentId, NotificationType type) {
        if (receiverId.equals(senderId)) {
            return;
        }

        Long notificationId = insert(receiverId, type, "/community/" + postId);

        notificationMapper.insertComment(notificationId, postCommentId);
    }

    @Override
    @Transactional
    public void createBudgetPeriod(Long userId, Long budgetPeriodId) {
        Long notificationId = insert(userId, NotificationType.BUDGET_PERIOD, "/budget");

        notificationMapper.insertBudget(notificationId, budgetPeriodId);
    }

    @Override
    @Transactional
    public void createDeadlineIfStageToday(Long userId, Long figureId, String figureName, FigureStatus status, LocalDate baseDate) {
        if (baseDate == null) {
            return;
        }

        int daysBefore = (int) ChronoUnit.DAYS.between(LocalDate.now(), baseDate);

        if (!STAGE_DAYS.contains(daysBefore)) {
            return;
        }

        createDeadline(userId, figureId, figureName, status, daysBefore);
    }

    @Override
    @Transactional
    public void createTodayDeadlines() {
        LocalDate today = LocalDate.now();
        List<LocalDate> baseDates = new ArrayList<>();

        for (Integer days : STAGE_DAYS) {
            baseDates.add(today.plusDays(days));
        }
        for (NotificationDeadlineTargetVO target : notificationMapper.selectDeadlineTargets(baseDates)) {
            int daysBefore = (int) ChronoUnit.DAYS.between(today, target.getBaseDate());

            createDeadline(target.getUserId(), target.getFigureId(), target.getName(), target.getStatus(), daysBefore);
        }
    }

    /* 미구매는 예약마감일, 예약완료는 잔금 기한 알림. 그 밖의 상태는 만들지 않는다 */
    private void createDeadline(Long userId, Long figureId, String figureName, FigureStatus status, int daysBefore) {
        NotificationType type;

        if (status == FigureStatus.UNPURCHASED) {
            type = NotificationType.DEADLINE_UNPURCHASED;
        } else if (status == FigureStatus.RESERVED) {
            type = NotificationType.DEADLINE_RESERVED;
        } else {
            return;
        }

        Long notificationId = insert(userId, type, "/figures/" + figureId);

        notificationMapper.insertFigure(notificationId, figureId, figureName, daysBefore);
    }

    private Long insert(Long userId, NotificationType type, String url) {
        notificationMapper.insert(userId, type, url);

        return notificationMapper.selectLastInsertId();
    }
}
