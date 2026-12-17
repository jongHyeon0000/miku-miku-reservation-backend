package com.jong.mikumikureservationbackend.controller.post.doc;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

/* PostTabController의 Swagger 설명 전용 인터페이스. 로직은 PostTabController에만 둔다 */
@Tag(name = "커뮤니티 탭", description = "커뮤니티 글의 탭. 고정 탭은 일반(GENERAL), 공지(NOTICE, 관리자만 작성), 템플릿 신청(TEMPLATE_REQUEST)이고, 그 밖의 탭은 관리자가 만든다(관리자 탭 관리).")
public interface PostTabControllerDocs {

    @Operation(
            summary = "탭 목록 조회 (예: 목록 탭 바, 글쓰기 탭 선택지)",
            description = "탭 전체를 순서(sortOrder)대로 돌려준다. 고정 탭이 앞(1 공지, 2 일반, 3 템플릿 신청)이고 관리자가 만든 탭은 그 뒤에 관리자가 정한 순서다.\n\n"
                    + "응답: postTabId, code(고정 탭만, 관리자가 만든 탭은 생략), name, sortOrder, "
                    + "writable(지금 사용자가 이 탭에 글을 쓸 수 있는지, 공지는 관리자만 true. 글쓰기 탭 선택지에 true인 것만 보여 준다), "
                    + "movable(글 수정 때 이 탭으로 옮기거나 이 탭에서 옮길 수 있는지, 공지와 템플릿 신청은 false)\n\n"
                    + "템플릿 신청 글쓰기의 안내 문구는 code가 TEMPLATE_REQUEST인 탭을 보고 프론트가 띄운다")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "postTabId, code, name, sortOrder, writable, movable 목록")
    })
    ApiResponse<List<PostTabVO>> getList();
}
