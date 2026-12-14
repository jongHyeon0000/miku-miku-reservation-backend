package com.jong.mikumikureservationbackend.common.constant;

import com.jong.mikumikureservationbackend.common.exception.BusinessException;

/* 썸네일이 붙는 대상의 종류. DB thumbnail_image.target_type에는 이름(FIGURE 등)이 저장되고, URL과 업로드 폴더에는 urlValue를 쓴다 */
public enum ThumbnailTarget {

    FIGURE("figure"),
    SHOP_GROUP("shop-group"),
    SHOP("shop"),
    PRODUCT_TYPE_GROUP("product-type-group"),
    PRODUCT_TYPE("product-type"),
    SERIES_GROUP("series-group"),
    SERIES("series"),
    CHARACTER_GROUP("character-group"),
    CHARACTER("character"),
    MAKER_GROUP("maker-group"),
    MAKER("maker"),
    USER("user"),

    // 템플릿의 공식 이미지(개발자 계정 소유). 업로드 API의 대상이 아니라 가져오기 SQL이 읽는다
    TEMPLATE("template"),
    TEMPLATE_SHOP_GROUP("template-shop-group"),
    TEMPLATE_SHOP("template-shop"),
    TEMPLATE_PRODUCT_TYPE_GROUP("template-product-type-group"),
    TEMPLATE_PRODUCT_TYPE("template-product-type"),
    TEMPLATE_SERIES_GROUP("template-series-group"),
    TEMPLATE_SERIES("template-series"),
    TEMPLATE_CHARACTER_GROUP("template-character-group"),
    TEMPLATE_CHARACTER("template-character"),
    TEMPLATE_MAKER_GROUP("template-maker-group"),
    TEMPLATE_MAKER("template-maker");

    private final String urlValue;

    ThumbnailTarget(String urlValue) {
        this.urlValue = urlValue;
    }

    public String getUrlValue() {
        return urlValue;
    }

    /* URL 경로 값(shop-group 등)을 종류로 바꾼다. 모르는 값이면 400 */
    public static ThumbnailTarget fromUrlValue(String value) {
        for (ThumbnailTarget target : values()) {
            if (target.urlValue.equals(value)) {
                return target;
            }
        }

        throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "알 수 없는 썸네일 대상 종류입니다");
    }
}
