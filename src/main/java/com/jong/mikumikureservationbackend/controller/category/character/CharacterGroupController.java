package com.jong.mikumikureservationbackend.controller.category.character;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.category.character.doc.CharacterGroupControllerDocs;
import com.jong.mikumikureservationbackend.service.category.character.CharacterGroupService;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterGroupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/category/character-group")
@RequiredArgsConstructor
public class CharacterGroupController implements CharacterGroupControllerDocs {

    private final CharacterGroupService characterGroupService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<List<CharacterGroupVO>> getTree() {
        return ApiResponse.ok("조회가 완료되었습니다.", characterGroupService.getTree(currentUser.getId()));
    }

    @Override
    @DeleteMapping("/{characterGroupId}")
    public ApiResponse<Void> delete(
            @PathVariable Long characterGroupId) {
        characterGroupService.delete(currentUser.getId(), characterGroupId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @GetMapping("/{characterGroupId}/usage")
    public ApiResponse<UsageResponseVO> getUsage(
            @PathVariable Long characterGroupId) {
        return ApiResponse.ok("조회가 완료되었습니다.", characterGroupService.getUsage(currentUser.getId(), characterGroupId));
    }
}
