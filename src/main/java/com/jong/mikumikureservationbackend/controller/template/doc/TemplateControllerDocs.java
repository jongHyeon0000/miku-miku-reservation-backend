package com.jong.mikumikureservationbackend.controller.template.doc;

import com.jong.mikumikureservationbackend.common.constant.TemplateSearchType;
import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportItemsRequestVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplatePreviewResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/* TemplateController의 Swagger 설명 전용 인터페이스. 로직은 TemplateController에만 둔다 */
@Tag(name = "템플릿", description = "미리 만들어 둔 분류 묶음(예: 동방프로젝트)을 내 분류로 가져온다. 가져온 분류는 직접 만든 것과 똑같이 수정, 삭제할 수 있다.")
public interface TemplateControllerDocs {

    @Operation(
            summary = "템플릿 목록 조회, 검색 (예: 동방프로젝트, 시라유키 히나로 검색)",
            description = "쿼리: templateType: 템플릿 종류 (없으면 전체), searchType: 검색 대상 (NAME_ITEM 템플릿 이름+항목 이름, NAME 템플릿 이름, ITEM 항목 이름, 없으면 NAME_ITEM), keyword: 검색어 (앞뒤 공백을 뺀다, 없거나 비면 검색 없이 전체 목록)\n\n"
                    + "검색: 부분 일치. 항목 이름은 하위 항목(캐릭터, 판매처, 종류, 시리즈, 제조사)만 대상이고 상위 그룹 이름은 제외한다\n\n"
                    + "정렬: 종류 → 이름 순.\n\n"
                    + "전체: 검색어가 없으면 종류마다 맨 앞에 \"전체\" 줄(예: 전체 시리즈)을 넣는다. templateId가 없고, itemCount는 그 종류 모든 템플릿 항목의 합(중복 제외)이다. 템플릿이 없는 종류에는 넣지 않는다\n\n"
                    + "응답: templateId(\"전체\" 줄은 없음), templateType, name, description, itemCount(가져오면 만들어지는 하위 항목 수, 상위 그룹 제외), thumbnailUrl(대표 이미지), matched(검색어가 걸린 하위 항목 이름 배열. 항목이 걸린 템플릿에만 있고 없으면 생략)\n\n"
                    + "templateType: SHOP 판매처, PRODUCT_TYPE 종류, SERIES 시리즈, CHARACTER 장르/캐릭터, MAKER 제조사")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "템플릿 목록 (없으면 빈 배열)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "templateType 또는 searchType이 정해진 값이 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "토큰 없음, 만료")
    })
    ApiResponse<List<TemplateVO>> getList(
            @Parameter(description = "템플릿 종류 (생략하면 전체)", example = "CHARACTER") TemplateType templateType,
            @Parameter(description = "검색 대상 (NAME_ITEM, NAME, ITEM)", example = "ITEM") TemplateSearchType searchType,
            @Parameter(description = "검색어", example = "시라유키 히나") String keyword);

    @Operation(
            summary = "템플릿 가져오기 미리보기, DB 변경 없음 (예: 동방프로젝트)",
            description = "가져오기 전에 확인창을 띄우려고 쓴다.\n\n"
                    + "쿼리: templateId가 있으면 그 템플릿, 없으면 templateType 종류의 모든 템플릿 항목의 합(중복 제외, 목록의 \"전체\" 줄)\n\n"
                    + "응답: templateId(전체면 null), name, addCount(새로 추가될 하위 항목 수), skippedCount(제외될 수), "
                    + "added(새로 추가될 항목, skipped와 같은 모양, 없으면 빈 배열), "
                    + "skipped(제외될 항목을 상위 그룹별로 묶음: groupName, items[{id, name, description, thumbnailUrl}]. id는 항목의 마스터 id로 항목 가져오기(import-items)에 보낸다. 설명, 이미지는 템플릿의 값이고 없으면 생략, 제외 항목이 없으면 빈 배열)\n\n"
                    + "제외 기준: 템플릿에 든 항목(전역 마스터) 중 이미 내 목록에 연결된 항목")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "addCount, skippedCount, added, skipped"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "templateType, templateId 둘 다 없음, templateType이 정해진 값이 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "토큰 없음, 만료"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 템플릿, templateType과 템플릿 종류가 다름")
    })
    ApiResponse<TemplatePreviewResponseVO> preview(
            @Parameter(description = "템플릿 종류 (templateId가 없을 때 필수)", example = "SERIES") TemplateType templateType,
            @Parameter(description = "템플릿 id (생략하면 그 종류 전체)", example = "1") Long templateId);

    @Operation(
            summary = "템플릿 가져오기 (예: 동방프로젝트)",
            description = "요청 본문 없음. 대상(쿼리 templateType, templateId)은 미리보기와 같다. 템플릿에 든 분류(전역 마스터 항목)를 내 목록에 연결한다(복사하지 않는다). 전부 성공하거나 전부 취소된다.\n\n"
                    + "상위 그룹: 내 목록에 없으면 연결한다. 그 상위의 기본 하위({상위명} 기타)도 함께 연결한다.\n\n"
                    + "하위 항목: 이미 내 목록에 있으면 건너뛰고 없으면 연결한다.\n\n"
                    + "이미지, 설명, 판매처 주소: 마스터의 값을 모든 사용자가 같이 본다.\n\n"
                    + "응답: addedCount(추가된 하위 항목 수), skippedCount(건너뛴 수)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "addedCount, skippedCount (모두 이미 있으면 addedCount 0, 그래도 200)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "templateType, templateId 둘 다 없음, templateType이 정해진 값이 아님"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "토큰 없음, 만료"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "없는 템플릿, templateType과 템플릿 종류가 다름")
    })
    ApiResponse<TemplateImportResponseVO> importTemplate(
            @Parameter(description = "템플릿 종류 (templateId가 없을 때 필수)", example = "SERIES") TemplateType templateType,
            @Parameter(description = "템플릿 id (생략하면 그 종류 전체)", example = "1") Long templateId);

    @Operation(
            summary = "템플릿 항목 가져오기, 고른 항목만 여러 종류 한 번에 (예: 카사네 테토 + 판매처 하나)",
            description = "본문 items[]에 종류(templateType)별로 고른 ids(미리보기 items[].id)만 내 목록에 연결한다. 템플릿을 고르지 않고 그 종류의 어느 템플릿에든 든 항목이면 된다. 같은 종류가 여러 번 오면 합친다. 모든 종류를 먼저 검사하고, 전부 성공하거나 전부 취소된다.\n\n"
                    + "상위 그룹: 내 목록에 없으면 연결하고, 그 상위의 기본 하위({상위명} 기타)도 함께 연결한다(통째 가져오기와 같다).\n\n"
                    + "하위 항목: 이미 내 목록에 있으면 건너뛰고 없으면 연결한다. 가져온 항목의 id는 보낸 id 그대로라 상품 등록에 바로 쓴다.\n\n"
                    + "응답: addedCount(추가된 하위 항목 수), skippedCount(건너뛴 수). 모든 종류의 합")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "addedCount, skippedCount (모두 이미 있으면 addedCount 0, 그래도 200)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "items가 비었음, templateType 없음, 정해진 값이 아님, ids가 비었음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "토큰 없음, 만료"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "ids 중 하나라도 그 종류의 템플릿에 없음 (아무것도 가져오지 않음)")
    })
    ApiResponse<TemplateImportResponseVO> importItems(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(name = "여러 종류", value = "{\"items\": [{\"templateType\": \"CHARACTER\", \"ids\": [31]}, {\"templateType\": \"PRODUCT_TYPE\", \"ids\": [5]}, {\"templateType\": \"SHOP\", \"ids\": [16]}]}")))
            TemplateImportItemsRequestVO request);
}
