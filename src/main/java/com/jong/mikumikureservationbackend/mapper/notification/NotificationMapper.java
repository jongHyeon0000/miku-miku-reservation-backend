package com.jong.mikumikureservationbackend.mapper.notification;

import com.jong.mikumikureservationbackend.common.constant.NotificationType;
import com.jong.mikumikureservationbackend.vo.notification.NotificationDeadlineTargetVO;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationResponseVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface NotificationMapper {

    int countUnread(@Param("userId") Long userId);

    /* 최신순 size개. 종류별 보여 줄 값을 자식 테이블과 원본에서 JOIN한다 */
    List<NotificationResponseVO> selectRecent(@Param("userId") Long userId, @Param("size") int size);

    /* 이미 읽은 알림도 1(찾은 행 수)을 돌려준다. 남의 알림, 없는 번호면 0 */
    int updateRead(@Param("userId") Long userId, @Param("notificationId") Long notificationId);

    int updateReadAll(@Param("userId") Long userId);

    int insert(@Param("userId") Long userId, @Param("notificationType") NotificationType notificationType,
               @Param("url") String url);

    Long selectLastInsertId();

    int insertComment(@Param("notificationId") Long notificationId, @Param("postCommentId") Long postCommentId);

    int insertFigure(@Param("notificationId") Long notificationId, @Param("figureId") Long figureId,
                     @Param("figureName") String figureName, @Param("daysBefore") int daysBefore,
                     @Param("baseDate") LocalDate baseDate);

    int insertBudget(@Param("notificationId") Long notificationId, @Param("budgetPeriodId") Long budgetPeriodId);

    /* 활성 사용자의 미구매 상품 중 예약마감일, 예약완료 상품 중 잔금 기한이 baseDates에 드는 것 (마감 스케줄러) */
    List<NotificationDeadlineTargetVO> selectDeadlineTargets(@Param("baseDates") List<LocalDate> baseDates);
}
