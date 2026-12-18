package com.jong.mikumikureservationbackend.common.constant;

/* 커뮤니티 글과 댓글의 상태. 삭제와 탈퇴는 행을 지우지 않고 이 값만 바꾼다 */
public enum PostStatus {

    /** 정상 */
    NORMAL,
    /** 본인이 삭제 */
    DELETED,
    /** 관리자가 삭제 */
    ADMIN_DELETED,
    /** 작성자가 탈퇴 */
    WITHDRAWN
}
