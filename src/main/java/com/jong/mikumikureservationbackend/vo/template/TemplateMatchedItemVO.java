package com.jong.mikumikureservationbackend.vo.template;

import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* 매퍼 조회 결과: 검색어가 걸린 템플릿 하위 항목 한 건 */
@Getter
@Setter
@NoArgsConstructor
public class TemplateMatchedItemVO {

    /* templateId는 종류마다 따로 매겨지므로 종류와 함께 써야 템플릿 하나가 정해진다 */
    private TemplateType templateType;
    private Long templateId;
    private String name;
}
