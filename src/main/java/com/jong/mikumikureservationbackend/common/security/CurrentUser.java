package com.jong.mikumikureservationbackend.common.security;

public interface CurrentUser {

    Long getId();

    /* 관리자(users.role = ADMIN)인지. 권한은 요청마다 DB에서 읽은 값이다 */
    boolean isAdmin();
}
