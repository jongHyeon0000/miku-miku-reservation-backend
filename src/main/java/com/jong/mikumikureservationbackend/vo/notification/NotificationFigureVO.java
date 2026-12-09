package com.jong.mikumikureservationbackend.vo.notification;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 마감 임박 알림 (테이블 notification_figure)
 * 상품은 지우면 행이 없어지므로 이름을 알림을 만들 때 남긴다. 단계와 기준일은 알림 자체의 정보다.
 */
@Schema(description = "마감 임박 알림의 보여 줄 값 (모두 알림을 만든 순간의 값)")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationFigureVO {

    /** PK이자 알림 */
    @Schema(description = "알림 id (응답에서는 생략)")
    private Long notificationId;

    /** 상품 (지워지면 NULL) */
    @Schema(description = "상품 id (응답에서는 생략)")
    private Long figureId;

    /** 알림을 만들 때의 상품 이름 */
    @Schema(description = "상품 이름", example = "하츠네 미쿠 1/7")
    private String figureName;

    /** 며칠 전 단계 (60, 30, 14, 7, 1) */
    @Schema(description = "며칠 전 단계: 60, 30, 14, 7, 1 (1이면 내일)", example = "7")
    private Integer daysBefore;

    /** 알림을 만들 때의 기준일 (미구매는 예약마감일, 예약완료는 잔금 기한) */
    @Schema(description = "기준일. 미구매는 예약마감일, 예약완료는 잔금 기한", example = "2026-12-15")
    private LocalDate baseDate;
}
