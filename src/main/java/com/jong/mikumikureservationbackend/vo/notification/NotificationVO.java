package com.jong.mikumikureservationbackend.vo.notification;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.jong.mikumikureservationbackend.common.constant.NotificationType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 알림 (테이블 notification)
 * 테이블과 1:1인 순수 VO. 종류별 대상과 보여 줄 값은 자식 테이블에 있다.
 */
@Schema(description = "알림 (테이블 notification과 1:1)")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationVO {

    /** PK */
    @Schema(description = "알림 id", example = "12")
    private Long notificationId;

    /** 받는 사람 */
    @Schema(description = "받는 사람 id (응답에서는 생략)", example = "1")
    private Long userId;

    /** 알림 종류 */
    @Schema(description = "알림 종류. 프론트는 이 값으로 문구를 고른다", example = "COMMENT_MENTION")
    private NotificationType notificationType;

    /** 누르면 이동할 화면 경로 */
    @Schema(description = "누르면 이동할 화면 경로", example = "/community/5")
    private String url;

    /** 읽음 여부 */
    @Schema(description = "읽음 여부", example = "false")
    private Boolean isRead;

    /** 생성일 */
    @Schema(description = "만든 때", example = "2026-12-08T10:20:00")
    private LocalDateTime createdAt;
}
