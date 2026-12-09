package com.jong.mikumikureservationbackend.controller.notification;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.notification.doc.NotificationControllerDocs;
import com.jong.mikumikureservationbackend.service.notification.NotificationService;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationResponseVO;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationUnreadCountResponseVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
public class NotificationController implements NotificationControllerDocs {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping("/unread-count")
    public ApiResponse<NotificationUnreadCountResponseVO> getUnreadCount() {
        int unreadCount = notificationService.getUnreadCount(currentUser.getId());

        return ApiResponse.ok("조회가 완료되었습니다.", new NotificationUnreadCountResponseVO(unreadCount));
    }

    @Override
    @GetMapping
    public ApiResponse<List<NotificationResponseVO>> getRecent() {
        return ApiResponse.ok("조회가 완료되었습니다.", notificationService.getRecent(currentUser.getId()));
    }

    @Override
    @PatchMapping("/{notificationId}/read")
    public ApiResponse<Void> read(@PathVariable Long notificationId) {
        notificationService.read(currentUser.getId(), notificationId);

        return ApiResponse.ok("수정이 완료되었습니다.");
    }

    @Override
    @PatchMapping("/read-all")
    public ApiResponse<Void> readAll() {
        notificationService.readAll(currentUser.getId());

        return ApiResponse.ok("수정이 완료되었습니다.");
    }
}
