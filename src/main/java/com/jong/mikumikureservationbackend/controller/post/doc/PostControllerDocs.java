package com.jong.mikumikureservationbackend.controller.post.doc;

import com.jong.mikumikureservationbackend.common.constant.PostSearchType;
import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.post.PostPageResponseVO;
import com.jong.mikumikureservationbackend.vo.post.PostVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/* PostController의 Swagger 설명 전용 인터페이스. 로직은 PostController에만 둔다 */
@Tag(name = "커뮤니티 게시글", description = "커뮤니티 글. 글마다 탭(GET /api/post-tab)이 있다. 모든 사용자의 글을 볼 수 있고 수정은 본인 글만, 삭제는 본인 글과 관리자만 된다. 공지 탭은 관리자만 쓴다. 관리자는 아무 글이나 강조 게시글로 고정할 수 있다. 삭제(본인, 관리자), 탈퇴한 글은 행을 지우지 않고 status로 구분하며 내용은 응답에 나가지 않는다.")
public interface PostControllerDocs {

    @Operation(
            summary = "게시글 목록 조회와 검색 (예: 최신 글 10개, 공지 탭 글, 제목에 미쿠가 들어간 글)",
            description = "쿼리: authorId: 그 사용자의 정상 글만 (user id 완전 일치, 프로필의 글 더보기용, 검색어와 함께 쓰면 둘 다 적용), postTabId: 그 탭의 글만 (없으면 모든 탭), searchType: 검색 대상 (TITLE_CONTENT 제목+내용, TITLE 제목, CONTENT 내용, AUTHOR 사용자명, 없으면 TITLE_CONTENT), keyword: 검색어 (앞뒤 공백을 뺀다, 없거나 비면 검색 없이 전체 목록), "
                    + "page: 페이지 번호 (1부터, 기본 1), size: 한 페이지 개수 (기본 10)\n\n"
                    + "검색: keyword나 authorId가 있으면 정상(NORMAL) 글만 대상이다. 제목, 내용은 부분 일치(내용은 저장된 HTML 원문 기준)이고 사용자명은 완전 일치(이름 중복 허용이라 같은 이름의 다른 사용자 글도 나온다). totalCount, totalPages는 검색 결과 기준이다\n\n"
                    + "강조 게시글: keyword, authorId가 없으면 강조 게시글 전체(탭과 상관없이 정상 글만, 최신순)가 highlights로 매 페이지 같은 값으로 나오고, items, totalCount, totalPages에서는 빠진다(탭 목록도 같다). keyword나 authorId가 있으면 highlights는 빈 배열이고 강조 게시글도 조건에 맞으면 items에 일반 글처럼 나온다\n\n"
                    + "응답: highlights(items와 같은 모양), items(postId, userId(작성자 id, 프로필 조회 GET /api/user/{userId}에 쓴다), postTabId, postTabName, highlight, title, authorName, authorThumbnailUrl(없으면 생략), authorAdmin(작성자가 관리자인지), viewCount, commentCount, createdAt, status, mine), page, size, totalCount, totalPages. 최신순이고 본문은 없다. "
                    + "삭제(DELETED 본인, ADMIN_DELETED 관리자), 탈퇴(WITHDRAWN)한 글은 자리에 남지만 postId, status, createdAt만 나온다(userId, 탭, highlight도 나오지 않는다)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "highlights, items, page, size, totalCount, totalPages"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "page 또는 size가 1 미만, searchType이 허용 값이 아님")
    })
    ApiResponse<PostPageResponseVO> getPage(
            @Parameter(description = "작성자 user id (그 사용자의 정상 글만)", example = "1") Long authorId,
            @Parameter(description = "탭 id (그 탭의 글만, 없으면 모든 탭)", example = "2") Long postTabId,
            @Parameter(description = "검색 대상 (TITLE_CONTENT, TITLE, CONTENT, AUTHOR)", example = "TITLE") PostSearchType searchType,
            @Parameter(description = "검색어", example = "미쿠") String keyword,
            @Parameter(description = "페이지 번호 (1부터)", example = "1") int page,
            @Parameter(description = "한 페이지 개수 (기본 10)", example = "10") int size);

    @Operation(
            summary = "게시글 상세 조회 (예: 글 열기, 조회수 +1)",
            description = "호출할 때마다 조회수가 1 오르고 응답의 viewCount는 오른 뒤 값이다.\n\n"
                    + "응답: postId, userId(작성자 id), postTabId, postTabName, highlight, title, content(에디터 HTML), authorName, authorThumbnailUrl(없으면 생략), authorAdmin(작성자가 관리자인지), viewCount, commentCount, createdAt, updatedAt, status, mine")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "postId, userId, postTabId, postTabName, highlight, title, content, authorName, authorThumbnailUrl(없으면 생략), authorAdmin(작성자가 관리자인지), viewCount, commentCount, createdAt, updatedAt, status, mine"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 글, 삭제 또는 탈퇴한 글")
    })
    ApiResponse<PostVO> getDetail(
            @Parameter(description = "조회할 게시글 id", example = "12") Long postId);

    @Operation(
            summary = "게시글 등록 (예: 새 글 쓰기)",
            description = "요청 본문: postTabId: 탭 id (필수, GET /api/post-tab에서 writable이 true인 탭. 공지 탭은 관리자만), title: 제목 (필수, 200자 이하), content: 본문 에디터 HTML (필수, base64 이미지는 불가, 이미지는 에디터 이미지 업로드로 올리고 받은 url을 img src에 넣는다)\n\n"
                    + "응답: 등록된 글(상세와 같은 모양, viewCount 0, mine true)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "등록 예",
                    value = "{\"postTabId\":1,\"title\":\"이번 달 예약 마감 정리\",\"content\":\"<p>본문</p><p><img src=\\\"/uploads/1/editor-image/2026/10/abc.png\\\"></p>\"}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "등록된 글 (상세와 같은 모양)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "postTabId 없음, 제목, 본문 빈 값 또는 길이 초과, 본문에 base64 이미지"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "공지 탭인데 관리자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 탭")
    })
    ApiResponse<PostVO> create(PostVO request);

    @Operation(
            summary = "게시글 수정 (예: 제목, 본문 고치기, 탭 옮기기)",
            description = "요청 본문은 등록과 같다(postTabId, title, content 모두 보낸다). 탭을 바꿀 수 있지만 공지, 템플릿 신청 탭(GET /api/post-tab의 movable이 false)으로 옮기거나 그 탭에서 옮길 수는 없다. 관리자도 남의 글은 수정할 수 없다. 본문에서 뺀 이미지는 글과의 연결이 풀리고 1일 뒤 자동 정리된다.\n\n"
                    + "응답: 수정된 글(상세와 같은 모양, 조회수는 오르지 않는다)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "수정 예",
                    value = "{\"postTabId\":1,\"title\":\"수정한 제목\",\"content\":\"<p>수정한 본문</p>\"}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정된 글 (상세와 같은 모양)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "postTabId 없음, 제목, 본문 빈 값 또는 길이 초과, 본문에 base64 이미지, 공지, 템플릿 신청 탭으로 옮기거나 그 탭에서 옮김"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "남의 글"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 글, 삭제 또는 탈퇴한 글, 없는 탭")
    })
    ApiResponse<PostVO> update(
            @Parameter(description = "수정할 게시글 id", example = "12") Long postId,
            PostVO request);

    @Operation(
            summary = "게시글 삭제 (예: 내 글 지우기, 관리자가 남의 글 지우기)",
            description = "행을 지우지 않고 본인 글은 status를 DELETED로, 관리자가 지운 남의 글은 ADMIN_DELETED로 바꾼다(관리자가 자기 글을 지우면 DELETED). 프론트는 ADMIN_DELETED를 \"관리자가 삭제한 글\"로 보여 준다. 내용, 이미지는 보관하고 응답에는 나가지 않는다. 그 글의 댓글은 그대로 남지만 글이 삭제되어 댓글 목록은 조회되지 않는다.\n\n"
                    + "응답: 성공 시 data 없음")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공 시 data 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "남의 글 (관리자가 아님)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 글, 이미 삭제 또는 탈퇴한 글")
    })
    ApiResponse<Void> delete(
            @Parameter(description = "삭제할 게시글 id", example = "12") Long postId);

    @Operation(
            summary = "강조 게시글 지정, 해제 (예: 관리자가 정리글 고정)",
            description = "관리자만 쓴다. 탭과 상관없이 남의 글도 강조 게시글로 고정하거나 해제한다. 강조 게시글은 목록(GET /api/post)의 highlights로 매 페이지 맨 위에 나온다. 글의 updatedAt은 바뀌지 않는다.\n\n"
                    + "요청 본문: highlight: true 강조, false 해제 (필수)\n\n"
                    + "응답: 바뀐 글(상세와 같은 모양, 조회수는 오르지 않는다)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "강조 지정", value = "{\"highlight\":true}"),
            @ExampleObject(name = "강조 해제", value = "{\"highlight\":false}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "바뀐 글 (상세와 같은 모양)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "highlight 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 글, 삭제 또는 탈퇴한 글")
    })
    ApiResponse<PostVO> updateHighlight(
            @Parameter(description = "강조를 바꿀 게시글 id", example = "12") Long postId,
            PostVO request);
}
