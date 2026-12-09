package com.jong.mikumikureservationbackend.vo.notification.response;

import com.jong.mikumikureservationbackend.vo.notification.NotificationBudgetVO;
import com.jong.mikumikureservationbackend.vo.notification.NotificationCommentVO;
import com.jong.mikumikureservationbackend.vo.notification.NotificationFigureVO;
import com.jong.mikumikureservationbackend.vo.notification.NotificationVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* 알림 목록의 한 줄. 알림 본체에 추가 동작 대상과 종류별 보여 줄 값(comment, figure, budget 중 하나)이 더해진다 */
@Schema(description = "알림 목록의 한 줄")
@Getter
@Setter
@NoArgsConstructor
public class NotificationResponseVO extends NotificationVO {

    /** [response] 이동한 뒤 추가 동작 대상 종류. 지금은 COMMENT뿐 */
    @Schema(description = "이동한 뒤 추가 동작 대상 종류. 지금은 COMMENT(그 답글까지 내려감)뿐이고, 없으면 빠진다", example = "COMMENT")
    private String targetType;

    /** [response] 추가 동작 대상 id */
    @Schema(description = "추가 동작 대상 id (COMMENT면 답글 id)", example = "34")
    private Long targetId;

    /** [notification_comment joined] 답글 멘션의 보여 줄 값 */
    @Schema(description = "답글 멘션(COMMENT_MENTION)일 때만")
    private NotificationCommentVO comment;

    /** [notification_figure joined] 마감 임박의 보여 줄 값 */
    @Schema(description = "마감 임박(DEADLINE_UNPURCHASED, DEADLINE_RESERVED)일 때만")
    private NotificationFigureVO figure;

    /** [notification_budget joined] 예산 기간 초기화의 보여 줄 값 */
    @Schema(description = "예산 기간 초기화(BUDGET_PERIOD)일 때만")
    private NotificationBudgetVO budget;
}
