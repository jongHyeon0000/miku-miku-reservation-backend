# miku-miku-reservation-backend

**예약 구매하는 굿즈(피규어 등)를 한곳에 모아 기록하는 장부 시스템의 백엔드 REST API**

![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.8-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-6DB33F?logo=springsecurity&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis-4.0.1-000000)
![MariaDB](https://img.shields.io/badge/MariaDB-003545?logo=mariadb&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Nginx](https://img.shields.io/badge/Nginx-009639?logo=nginx&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)

- 서비스: https://miku-miku-reservation.com
- API 문서: https://miku-miku-reservation.com/swagger-ui.html

## 목차

- [소개](#소개)
- [주요 기능](#주요-기능)
- [기술 스택](#기술-스택)
- [시스템 구성](#시스템-구성)
- [폴더 구조](#폴더-구조)
- [API 문서](#api-문서)
- [배포](#배포)
- [관련 저장소](#관련-저장소)

## 소개

상품마다 어디서, 얼마에, 어떤 방식으로 샀는지와 지금 어느 단계인지를 남긴다.

상품 상태는 아래 순서로만 전이된다.

![상품 상태 전이](doc/readme/status-flow.svg)

## 주요 기능

| 구분 | 내용 |
|---|---|
| 상품 관리 | 등록, 수정, 삭제(단건, 일괄), 목록·상세 조회, 상태 전이(단건, 일괄), 등록 폼 선택지 일괄 조회. 일괄 처리는 전부 성공 또는 전부 실패 |
| 분류 관리 | 판매처, 종류, 시리즈, 장르·캐릭터, 제조사를 상위·하위 분류로 관리. 삭제 전 영향 상품 수 조회, 삭제 시 사용 중인 상품은 '기타 > 기타'로 이동 |
| 템플릿 | 분류 템플릿 목록 조회·검색, 가져오기 미리보기, 전체 가져오기, 항목 단위 가져오기(여러 축 한 번에) |
| 예산 | 예산 시작, 설정 변경, 사용 여부 변경, 증감 내역 관리, 결제 시 예산 초과 확인, 다음 기간 자동 생성(매일 00:10) |
| 알림 | 마감 알림 자동 생성(매일 00:20, 마감 60·30·14·7·1일 전), 댓글 멘션, 예산 기간 초기화 알림, 읽음 처리 |
| 커뮤니티 | 게시글 등록·수정·삭제, 목록 조회와 검색, 상세 조회(조회수), 댓글과 답글, 사용자 프로필과 최근 글·댓글 조회 |
| 이미지 | 에디터, 썸네일, 댓글 이미지 업로드. 상세 설명 HTML의 에디터 이미지를 상품·게시글에 연결 |
| 계정 | 이메일 인증 가입, 로그인, 아이디 찾기, 비밀번호 재설정과 변경, 프로필 변경, 탈퇴 |

## 기술 스택

| 구분 | 사용 기술 |
|---|---|
| 언어, 프레임워크 | Java 17, Spring Boot 4.0.8, Gradle |
| 데이터 | MyBatis, MariaDB, Redis (이메일 인증 코드) |
| 인증 | Spring Security, JWT (jjwt) |
| 스케줄링 | Spring `@Scheduled` (예산 기간 생성, 마감 알림 생성) |
| HTML 처리 | jsoup (에디터 이미지 경로 추출) |
| 메일 | Gmail SMTP (HTML 메일 템플릿) |
| API 문서 | springdoc-openapi (Swagger UI) |
| 서버 | AWS Lightsail (Ubuntu), Nginx, Let's Encrypt |
| 배포 | GitHub Actions |

## 시스템 구성

![시스템 구성](doc/readme/architecture.svg)

## 폴더 구조

레이어(`controller`, `service`, `mapper`, `vo`) 아래에 도메인 폴더를 둔다.

```
src/main/java/com/jong/mikumikureservationbackend
├── common      공통 응답, 예외 처리, 상수, 보안(JWT), 스케줄러
├── config      보안, DB, 에디터, 스케줄링, Swagger, 설정 값
├── controller  API 엔드포인트 (auth, user, figure, category, template, budget, notification, post, editor, thumbnail)
├── service     비즈니스 로직 (인터페이스 + impl)
├── mapper      MyBatis 매퍼 인터페이스
└── vo          요청, 응답, 테이블 객체

src/main/resources
├── mapper      MyBatis SQL (XML)
└── mail        메일 HTML 템플릿
```

## API 문서

엔드포인트별 경로, 요청, 응답, 오류는 Swagger에서 확인한다.

- https://miku-miku-reservation.com/swagger-ui.html

문서 화면은 별도 계정(Basic 인증)으로 접근한다. API는 가입, 로그인 등 일부를 제외하고 `Authorization: Bearer` 토큰이 필요하다.

## 배포

`main` 브랜치에 푸시하면 GitHub Actions가 자동으로 배포한다.

![배포 흐름](doc/readme/deploy-flow.svg)

1. 소스나 빌드 설정(`src/**`, `build.gradle`, `settings.gradle`)이 바뀐 푸시에만 실행
2. `bootJar`로 jar 빌드 후 서버에 업로드
3. 이전 jar 백업, 새 jar로 교체 후 서비스 재시작
4. `/actuator/health`가 `UP`이 될 때까지 확인
5. 실패 시 백업한 이전 jar로 복구

## 관련 저장소

| 저장소 | 설명 |
|---|---|
| [miku-miku-reservation-frontend](https://github.com/jongHyeon0000/miku-miku-reservation-frontend) | React + TypeScript 프론트엔드 |
| [miku-miku-reservation-extension](https://github.com/jongHyeon0000/miku-miku-reservation-extension) | 빠른등록 크롬 확장 프로그램 (운영용) |
