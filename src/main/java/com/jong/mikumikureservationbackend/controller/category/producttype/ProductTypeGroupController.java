package com.jong.mikumikureservationbackend.controller.category.producttype;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.category.producttype.doc.ProductTypeGroupControllerDocs;
import com.jong.mikumikureservationbackend.service.category.producttype.ProductTypeGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.producttype.ProductTypeGroupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/category/product-type-group")
@RequiredArgsConstructor
public class ProductTypeGroupController implements ProductTypeGroupControllerDocs {

    private final ProductTypeGroupService productTypeGroupService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<List<ProductTypeGroupVO>> getTree() {
        return ApiResponse.ok("조회가 완료되었습니다.", productTypeGroupService.getTree(currentUser.getId()));
    }

    @Override
    @DeleteMapping("/{productTypeGroupId}")
    public ApiResponse<Void> delete(
            @PathVariable Long productTypeGroupId) {
        productTypeGroupService.delete(currentUser.getId(), productTypeGroupId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @GetMapping("/{productTypeGroupId}/usage")
    public ApiResponse<UsageResponseVO> getUsage(
            @PathVariable Long productTypeGroupId) {
        return ApiResponse.ok("조회가 완료되었습니다.", productTypeGroupService.getUsage(currentUser.getId(), productTypeGroupId));
    }
}
