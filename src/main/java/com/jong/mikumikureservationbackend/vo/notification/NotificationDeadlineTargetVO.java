package com.jong.mikumikureservationbackend.vo.notification;

import com.jong.mikumikureservationbackend.common.constant.FigureStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/* 마감 스케줄러가 찾은 오늘 단계 날인 상품 한 개 (조회 결과 전용, 응답에 쓰지 않음) */
@Getter
@Setter
@NoArgsConstructor
public class NotificationDeadlineTargetVO {

    /** [figure joined] 상품 */
    private Long figureId;

    /** [figure joined] 상품 주인 */
    private Long userId;

    /** [figure joined] 상품 이름 */
    private String name;

    /** [figure joined] 상품 상태 (미구매 또는 예약완료) */
    private FigureStatus status;

    /** [figure joined] 기준일 (미구매는 예약마감일, 예약완료는 잔금 기한) */
    private LocalDate baseDate;
}
