package com.jong.mikumikureservationbackend.controller.template.producttype;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.template.producttype.doc.ProductTypeControllerDocs;
import com.jong.mikumikureservationbackend.service.template.producttype.ProductTypeService;
import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeDeleteRequestVO;
import com.jong.mikumikureservationbackend.vo.template.producttype.ProductTypeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/template/product-type")
@RequiredArgsConstructor
public class ProductTypeController implements ProductTypeControllerDocs {

    private final ProductTypeService productTypeService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<PageResponseVO<ProductTypeVO>> getPage(
            @RequestParam(required = false) Long groupId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok("조회가 완료되었습니다.", productTypeService.getPage(currentUser.getId(), groupId, page, size));
    }

    @Override
    @DeleteMapping("/{productTypeId}")
    public ApiResponse<Void> delete(
            @PathVariable Long productTypeId) {
        productTypeService.delete(currentUser.getId(), productTypeId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @DeleteMapping
    public ApiResponse<Void> deleteAll(@RequestBody ProductTypeDeleteRequestVO request) {
        productTypeService.deleteAll(currentUser.getId(), request.getProductTypeIds());

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @GetMapping("/{productTypeId}/usage")
    public ApiResponse<UsageResponseVO> getUsage(
            @PathVariable Long productTypeId) {
        return ApiResponse.ok("조회가 완료되었습니다.", productTypeService.getUsage(currentUser.getId(), productTypeId));
    }
}
