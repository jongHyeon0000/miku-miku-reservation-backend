package com.jong.mikumikureservationbackend.vo.notification;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 예산 기간 초기화 알림 (테이블 notification_budget)
 * 테이블에는 기간 id만 있고, 보여 줄 값은 budget_period에서 JOIN한다(기간은 만든 뒤 바뀌지 않음).
 */
@Schema(description = "예산 기간 초기화 알림의 보여 줄 값")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationBudgetVO {

    /** PK이자 알림 */
    @Schema(description = "알림 id (응답에서는 생략)")
    private Long notificationId;

    /** 새 예산 기간 (지워지면 NULL) */
    @Schema(description = "예산 기간 id (응답에서는 생략)")
    private Long budgetPeriodId;

    /** [budget_period joined] 기간 시작일 */
    @Schema(description = "기간 시작일", example = "2026-12-01")
    private LocalDate startDate;

    /** [budget_period joined] 기간 종료일 */
    @Schema(description = "기간 종료일 (그날 포함)", example = "2026-12-31")
    private LocalDate endDate;

    /** [budget_period joined] 기본 예산(원) */
    @Schema(description = "기본 예산(원)", example = "300000")
    private Integer amount;
}
