package com.jong.mikumikureservationbackend.controller.category.maker;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.category.maker.doc.MakerGroupControllerDocs;
import com.jong.mikumikureservationbackend.service.category.maker.MakerGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.maker.MakerGroupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/category/maker-group")
@RequiredArgsConstructor
public class MakerGroupController implements MakerGroupControllerDocs {

    private final MakerGroupService makerGroupService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<List<MakerGroupVO>> getTree() {
        return ApiResponse.ok("조회가 완료되었습니다.", makerGroupService.getTree(currentUser.getId()));
    }

    @Override
    @DeleteMapping("/{makerGroupId}")
    public ApiResponse<Void> delete(
            @PathVariable Long makerGroupId) {
        makerGroupService.delete(currentUser.getId(), makerGroupId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @GetMapping("/{makerGroupId}/usage")
    public ApiResponse<UsageResponseVO> getUsage(
            @PathVariable Long makerGroupId) {
        return ApiResponse.ok("조회가 완료되었습니다.", makerGroupService.getUsage(currentUser.getId(), makerGroupId));
    }
}
