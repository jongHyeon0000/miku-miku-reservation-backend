package com.jong.mikumikureservationbackend.vo.template;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* 매퍼 조회 결과: 검색어가 걸린 템플릿 하위 항목 한 건 */
@Getter
@Setter
@NoArgsConstructor
public class TemplateMatchedItemVO {

    private Long templateId;
    private String name;
}
