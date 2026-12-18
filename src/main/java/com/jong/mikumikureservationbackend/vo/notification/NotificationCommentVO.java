package com.jong.mikumikureservationbackend.vo.notification;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.jong.mikumikureservationbackend.common.constant.PostStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 댓글 알림: 답글 멘션, 내 글 댓글, 내 템플릿 신청 글 댓글 (테이블 notification_comment)
 * 테이블에는 댓글 id만 있고, 보여 줄 값은 post_comment, post, users에서 JOIN한다.
 */
@Schema(description = "댓글 알림(답글 멘션, 내 글 댓글, 내 템플릿 신청 글 댓글)의 보여 줄 값")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationCommentVO {

    /** PK이자 알림 */
    @Schema(description = "알림 id (응답에서는 생략)")
    private Long notificationId;

    /** 내려갈 댓글, 답글 (지워지면 NULL) */
    @Schema(description = "댓글, 답글 id (응답에서는 생략, targetId와 같음)")
    private Long postCommentId;

    /** [users joined] 보낸 사람 이름 */
    @Schema(description = "보낸 사람 이름", example = "미쿠러버")
    private String senderName;

    /** [post joined] 글 제목. 글이 정상이 아니면 빠진다 */
    @Schema(description = "글 제목. 글이 삭제, 탈퇴 상태면 빠진다", example = "보카로 장르 추가 부탁드려요")
    private String postTitle;

    /** [post_comment joined] 댓글, 답글 전문. 정상이 아니면 빠진다 */
    @Schema(description = "댓글, 답글 전문(최대 1000자). 삭제, 탈퇴 상태면 빠진다", example = "저도 그거 예약했어요")
    private String content;

    /** [post joined] 글 상태 */
    @Schema(description = "글 상태", example = "NORMAL")
    private PostStatus postStatus;

    /** [post_comment joined] 댓글, 답글 상태 */
    @Schema(description = "댓글, 답글 상태", example = "NORMAL")
    private PostStatus commentStatus;
}
