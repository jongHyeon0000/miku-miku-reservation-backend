package com.jong.mikumikureservationbackend.vo.template;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* 매퍼 조회 결과: 내 분류에 이미 있어서 제외될 템플릿 항목 한 건 */
@Getter
@Setter
@NoArgsConstructor
public class TemplateSkippedItemVO {

    private Long id;
    private String groupName;
    private String name;
    private String description;
    private String thumbnailUrl;
}
