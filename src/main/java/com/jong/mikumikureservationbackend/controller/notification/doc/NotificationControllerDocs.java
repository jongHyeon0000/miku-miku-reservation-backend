package com.jong.mikumikureservationbackend.controller.notification.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationResponseVO;
import com.jong.mikumikureservationbackend.vo.notification.response.NotificationUnreadCountResponseVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

/* NotificationController의 Swagger 설명 전용 인터페이스. 로직은 NotificationController에만 둔다 */
@Tag(name = "알림", description = "알림 조회와 읽음 처리. 알림은 서버가 답글 멘션, 예산 기간 생성, 상품 저장, 마감 스케줄러(매일 00:20)에서 만들고, "
        + "만드는 API와 지우는 API는 없다. 모든 조회와 변경은 현재 사용자의 것만 대상으로 한다.")
public interface NotificationControllerDocs {

    @Operation(
            summary = "안 읽은 알림 수 (예: 알림 버튼의 빨간 숫자 3)",
            description = "화면을 옮길 때마다, 그리고 주기적으로 부른다. 실제 수를 그대로 돌려주고, 99를 넘으면 프론트가 99+로 보여 준다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "안 읽은 알림 수")
    })
    ApiResponse<NotificationUnreadCountResponseVO> getUnreadCount();

    @Operation(
            summary = "최신 알림 99개 (예: 알림 버튼을 눌러 목록 열기)",
            description = "최신순으로 읽은 것과 안 읽은 것 모두 최대 99개를 돌려준다.\n\n"
                    + "- `notificationType`으로 문구를 고르고, 보여 줄 값은 종류에 따라 `comment`, `figure`, `budget` 중 하나에 들어 있다.\n"
                    + "  - `DEADLINE_UNPURCHASED`, `DEADLINE_RESERVED`: `figure` (상품 이름, 며칠 전 60·30·14·7·1). 모두 알림을 만든 순간의 값\n"
                    + "  - `COMMENT_MENTION`(나를 멘션한 답글), `POST_COMMENT`(내 글에 달린 댓글), `TEMPLATE_REQUEST_COMMENT`(내 템플릿 신청 글에 달린 댓글): `comment` (보낸 사람, 글 제목, 댓글 전문, 글·댓글 상태). 원본의 지금 값이고, 삭제(본인, 관리자), 탈퇴된 글은 제목이, 댓글은 내용이 빠진다\n"
                    + "  - `BUDGET_PERIOD`: `budget` (기본 예산)\n"
                    + "- `url`: 누르면 이동할 화면. 대상이 지워졌어도 이동만 하고, 그 뒤(404 등)는 도착 화면이 맡는다.\n"
                    + "- `targetType`, `targetId`: 이동한 뒤 추가 동작. 지금은 `COMMENT`(그 댓글, 답글 위치까지 내려감)뿐이고 없으면 빠진다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "알림 목록")
    })
    ApiResponse<List<NotificationResponseVO>> getRecent();

    @Operation(
            summary = "알림 하나 읽음 (예: 목록에서 알림을 누를 때)",
            description = "그 알림을 읽음으로 바꾼다. 이미 읽은 알림이어도 성공한다. 부른 뒤 `url`로 이동한다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "읽음 처리됨 (응답 본문 없음)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 알림이거나 남의 알림")
    })
    ApiResponse<Void> read(@Parameter(description = "알림 id", example = "12") Long notificationId);

    @Operation(
            summary = "모두 읽음 (예: 목록의 [모두 읽음] 버튼)",
            description = "목록에 안 보이는 99개 밖의 알림까지, 안 읽은 알림 전부를 읽음으로 바꾼다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "읽음 처리됨 (응답 본문 없음)")
    })
    ApiResponse<Void> readAll();
}
