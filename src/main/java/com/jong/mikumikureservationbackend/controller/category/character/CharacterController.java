package com.jong.mikumikureservationbackend.controller.category.character;

import com.jong.mikumikureservationbackend.common.response.ApiResponse;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import com.jong.mikumikureservationbackend.controller.category.character.doc.CharacterControllerDocs;
import com.jong.mikumikureservationbackend.service.category.character.CharacterService;
import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import com.jong.mikumikureservationbackend.vo.common.UsageResponseVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterDeleteRequestVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/category/character")
@RequiredArgsConstructor
public class CharacterController implements CharacterControllerDocs {

    private final CharacterService characterService;
    private final CurrentUser currentUser;

    @Override
    @GetMapping
    public ApiResponse<PageResponseVO<CharacterVO>> getPage(
            @RequestParam(required = false) Long groupId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok("조회가 완료되었습니다.", characterService.getPage(currentUser.getId(), groupId, page, size));
    }

    @Override
    @DeleteMapping("/{characterId}")
    public ApiResponse<Void> delete(
            @PathVariable Long characterId) {
        characterService.delete(currentUser.getId(), characterId);

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @DeleteMapping
    public ApiResponse<Void> deleteAll(@RequestBody CharacterDeleteRequestVO request) {
        characterService.deleteAll(currentUser.getId(), request.getCharacterIds());

        return ApiResponse.ok("삭제가 완료되었습니다.");
    }

    @Override
    @GetMapping("/{characterId}/usage")
    public ApiResponse<UsageResponseVO> getUsage(
            @PathVariable Long characterId) {
        return ApiResponse.ok("조회가 완료되었습니다.", characterService.getUsage(currentUser.getId(), characterId));
    }
}
