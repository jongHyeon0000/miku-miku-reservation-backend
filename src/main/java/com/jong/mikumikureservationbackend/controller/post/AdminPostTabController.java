package com.jong.mikumikureservationbackend.controller.post;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.controller.post.doc.AdminPostTabControllerDocs;
import com.jong.mikumikureservationbackend.service.post.PostTabService;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/* /api/admin/** 은 SecurityConfig가 관리자(ADMIN)만 통과시킨다 */
@RestController
@RequestMapping("/api/admin/post-tab")
@RequiredArgsConstructor
public class AdminPostTabController implements AdminPostTabControllerDocs {

    private final PostTabService postTabService;

    @Override
    @GetMapping
    public ApiResponse<List<PostTabVO>> getList() {
        return ApiResponse.ok("조회가 완료되었습니다.", postTabService.getDeletableList());
    }

    @Override
    @PostMapping
    public ApiResponse<PostTabVO> create(@Valid @RequestBody PostTabVO request) {
        return ApiResponse.ok("저장이 완료되었습니다.", postTabService.create(request));
    }

    @Override
    @PutMapping("/{postTabId}")
    public ApiResponse<PostTabVO> update(
            @PathVariable Long postTabId,
            @Valid @RequestBody PostTabVO request) {
        return ApiResponse.ok("수정이 완료되었습니다.", postTabService.update(postTabId, request));
    }

    @Override
    @PutMapping("/order")
    public ApiResponse<List<PostTabVO>> updateOrder(@RequestBody PostTabVO request) {
        return ApiResponse.ok("수정이 완료되었습니다.", postTabService.updateOrder(request.getPostTabIds()));
    }

    @Override
    @DeleteMapping("/{postTabId}")
    public ApiResponse<Void> delete(
            @PathVariable Long postTabId) {
        postTabService.delete(postTabId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }
}
