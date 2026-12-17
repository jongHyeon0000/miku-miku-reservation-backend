package com.jong.mikumikureservationbackend.controller.post;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.post.doc.PostTabControllerDocs;
import com.jong.mikumikureservationbackend.service.post.PostTabService;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/post-tab")
@RequiredArgsConstructor
public class PostTabController implements PostTabControllerDocs {

    private final PostTabService postTabService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<List<PostTabVO>> getList() {
        return ApiResponse.ok("조회가 완료되었습니다.", postTabService.getList(currentUser.isAdmin()));
    }
}
