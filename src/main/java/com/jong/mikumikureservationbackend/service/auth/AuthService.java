package com.jong.mikumikureservationbackend.service.auth;

import com.jong.mikumikureservationbackend.vo.user.response.FindIdResponseVO;
import com.jong.mikumikureservationbackend.vo.user.request.LoginRequestVO;
import com.jong.mikumikureservationbackend.vo.user.response.LoginResponseVO;
import com.jong.mikumikureservationbackend.vo.user.UserVO;

public interface AuthService {

    /* 가입 시 분류 10개의 기본 '기타'를 내 목록에 연결한다 */
    UserVO signup(UserVO request);

    /* 가입용 인증 코드를 메일로 보낸다. 이미 가입된 이메일이면 거절한다 */
    void sendSignupEmailCode(String email);

    /* 아이디 찾기용 인증 코드를 메일로 보낸다. 가입되지 않은 이메일이면 거절한다 */
    void sendFindIdEmailCode(String email);

    /* 이메일 인증을 마친 이메일의 계정 아이디를 돌려준다. 인증 완료는 1회용으로 소모된다 */
    FindIdResponseVO findId(String email);

    /* 비밀번호 재설정용 인증 코드를 메일로 보낸다. 아이디와 이메일이 같은 계정일 때만 보낸다 */
    void sendResetPasswordEmailCode(String loginId, String email);

    /* 이메일 인증을 마친 계정의 비밀번호를 새로 정한다. 인증 완료는 1회용으로 소모된다 */
    void resetPassword(String loginId, String email, String newPassword);

    /* 로그인한 사용자의 닉네임과 자기소개를 함께 바꾸고 바뀐 내 정보를 돌려준다. 닉네임은 앞뒤 공백을 뺀 1~20자(중복 허용), 자기소개는 앞뒤 공백을 뺀 300자 이하이고 비어 있으면 지운다(NULL) */
    UserVO changeProfile(Long userId, String name, String biography);

    /* 로그인한 사용자의 비밀번호를 바꾼다. 현재 비밀번호가 맞아야 한다 */
    void changePassword(Long userId, String currentPassword, String newPassword);

    LoginResponseVO login(LoginRequestVO request);

    UserVO getMe(Long userId);

    /* 타인 프로필(아이디, 이메일 제외). 없거나 탈퇴한 사용자는 404 */
    UserVO getProfile(Long targetUserId);

    /* 업로드 파일은 DB 삭제가 커밋된 뒤에 지운다 */
    void withdraw(Long userId, String password);
}
