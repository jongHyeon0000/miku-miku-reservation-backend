package com.jong.mikumikureservationbackend.common.scheduler;

import com.jong.mikumikureservationbackend.service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/* 매일 00시 20분에 오늘이 단계 날(60, 30, 14, 7, 1일 전)인 상품에 마감 알림을 만든다(예산 스케줄러 00:10 다음) */
@Component
@RequiredArgsConstructor
public class DeadlineNotificationScheduler {

    private final NotificationService notificationService;

    @Scheduled(cron = "0 20 0 * * *")
    public void createTodayDeadlines() {
        notificationService.createTodayDeadlines();
    }
}
