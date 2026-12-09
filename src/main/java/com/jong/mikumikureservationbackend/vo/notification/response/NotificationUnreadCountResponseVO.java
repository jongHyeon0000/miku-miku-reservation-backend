package com.jong.mikumikureservationbackend.vo.notification.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/* 안 읽은 알림 수 */
@Schema(description = "안 읽은 알림 수")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationUnreadCountResponseVO {

    /** [response] 안 읽은 알림 수 (실제 수 그대로, 99 초과 표시는 프론트가 함) */
    @Schema(description = "안 읽은 알림 수. 실제 수 그대로이고 99를 넘으면 프론트가 99+로 보여 준다", example = "3")
    private Integer unreadCount;
}
