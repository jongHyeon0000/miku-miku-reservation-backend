package com.jong.mikumikureservationbackend.service.template;

import com.jong.mikumikureservationbackend.common.constant.TemplateSearchType;
import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportItemVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplatePreviewResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateVO;

import java.util.List;

public interface TemplateService {

    /** 템플릿 목록 (종류, 이름 순). templateType이 null이면 전체. 검색어가 없으면 종류마다 맨 앞에 "전체"(templateId 없음, 그 종류 모든 템플릿 항목의 합)를 넣는다. keyword가 있으면 searchType 대상으로 검색하고, 하위 항목이 걸린 템플릿에는 matched를 채운다 */
    List<TemplateVO> getList(TemplateType templateType, TemplateSearchType searchType, String keyword);

    /** 가져오기 미리보기: 추가될 항목과 이미 있어 제외될 항목. DB는 바꾸지 않는다. templateId가 없으면 templateType 전체. 없는 템플릿이거나 종류가 다르면 404, 둘 다 없으면 400 */
    TemplatePreviewResponseVO preview(Long userId, TemplateType templateType, Long templateId);

    /** 템플릿을 통째로 내 분류에 가져온다. 이미 있는 항목은 건너뛰고 나머지를 추가한다. 대상 규칙은 preview와 같다 */
    TemplateImportResponseVO importTemplate(Long userId, TemplateType templateType, Long templateId);

    /** 여러 종류의 템플릿 항목 몇 개만(종류별 ids) 한 번에 내 분류에 가져온다. 상위와 상위의 기본 기타는 통째 가져오기와 같이 연결한다. items가 비었거나 templateType, ids가 없으면 400, 템플릿에 없는 id가 하나라도 있으면 404(아무것도 가져오지 않음). 결과 수는 모든 종류의 합 */
    TemplateImportResponseVO importItems(Long userId, List<TemplateImportItemVO> items);
}
