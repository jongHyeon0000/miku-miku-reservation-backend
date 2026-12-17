package com.jong.mikumikureservationbackend.controller.post.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

/* AdminPostTabController의 Swagger 설명 전용 인터페이스. 로직은 AdminPostTabController에만 둔다 */
@Tag(name = "관리자 - 커뮤니티 탭 관리", description = "관리자 페이지 커뮤니티 관리 > 탭 관리. users.role = ADMIN만 부를 수 있고(아니면 403), 관리자가 만든 탭만 다룬다. 고정 탭(일반, 공지, 템플릿 신청)은 목록에 나오지 않고 수정, 삭제할 수 없다.")
public interface AdminPostTabControllerDocs {

    @Operation(
            summary = "관리자가 만든 탭 목록 조회 (예: 탭 관리 화면)",
            description = "고정 탭을 뺀 탭을 순서(sortOrder)대로 돌려준다.\n\n"
                    + "응답: postTabId, name, sortOrder, createdAt, updatedAt")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "postTabId, name, sortOrder, createdAt, updatedAt 목록"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님")
    })
    ApiResponse<List<PostTabVO>> getList();

    @Operation(
            summary = "탭 추가 (예: 굿즈 후기 탭 만들기)",
            description = "요청 본문: name: 탭 이름 (필수, 50자 이하, 앞뒤 공백을 뺀다). 순서는 받지 않고 맨 뒤로 넣는다\n\n"
                    + "응답: 추가된 탭(postTabId, name, sortOrder, createdAt, updatedAt)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "추가 예", value = "{\"name\":\"굿즈 후기\"}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "추가된 탭"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "이름 빈 값 또는 50자 초과"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님")
    })
    ApiResponse<PostTabVO> create(PostTabVO request);

    @Operation(
            summary = "탭 이름 수정 (예: 굿즈 후기 → 굿즈 리뷰)",
            description = "요청 본문: name: 탭 이름 (필수, 50자 이하). 순서는 바뀌지 않는다\n\n"
                    + "응답: 수정된 탭(postTabId, name, sortOrder, createdAt, updatedAt)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "수정 예", value = "{\"name\":\"굿즈 리뷰\"}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정된 탭"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "이름 빈 값 또는 50자 초과, 고정 탭"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 탭")
    })
    ApiResponse<PostTabVO> update(
            @Parameter(description = "수정할 탭 id", example = "7") Long postTabId,
            PostTabVO request);

    @Operation(
            summary = "탭 순서 변경 (예: 탭 관리 화면에서 순서를 바꾸고 저장)",
            description = "요청 본문: postTabIds: 관리자가 만든 탭 id 전부를 바꾼 순서대로 (필수, 빠지거나 중복되면 안 된다). "
                    + "서버가 고정 탭 뒤부터 이 순서대로 sortOrder를 다시 매긴다(고정 탭 순서는 바뀌지 않는다)\n\n"
                    + "응답: 바뀐 순서의 탭 목록(관리자 탭 목록과 같은 모양)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
            @ExampleObject(name = "순서 변경 예", value = "{\"postTabIds\":[9,7,8]}")
    }))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "바뀐 순서의 탭 목록"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "postTabIds 없음, 관리자가 만든 탭이 빠지거나 중복, 고정 탭이나 없는 id가 섞임"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님")
    })
    ApiResponse<List<PostTabVO>> updateOrder(PostTabVO request);

    @Operation(
            summary = "탭 삭제 (예: 굿즈 후기 탭 지우기)",
            description = "그 탭의 글을 모두 일반 탭으로 옮긴 뒤 탭을 지운다(글의 수정일은 바뀌지 않는다).\n\n"
                    + "응답: 성공 시 data 없음")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공 시 data 없음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "고정 탭"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "관리자가 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 탭")
    })
    ApiResponse<Void> delete(
            @Parameter(description = "삭제할 탭 id", example = "7") Long postTabId);
}
