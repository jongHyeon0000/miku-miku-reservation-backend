package com.jong.mikumikureservationbackend.service.post.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.PostSearchType;
import com.jong.mikumikureservationbackend.common.constant.PostStatus;
import com.jong.mikumikureservationbackend.common.constant.PostTabCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.post.PostEditorImageMapMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostTabMapper;
import com.jong.mikumikureservationbackend.service.editor.EditorImageService;
import com.jong.mikumikureservationbackend.service.post.PostService;
import com.jong.mikumikureservationbackend.vo.post.PostPageResponseVO;
import com.jong.mikumikureservationbackend.vo.post.PostTabVO;
import com.jong.mikumikureservationbackend.vo.post.PostVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostServiceImpl implements PostService {

    private final PostMapper postMapper;
    private final PostTabMapper postTabMapper;
    private final PostEditorImageMapMapper postEditorImageMapMapper;
    private final EditorImageService editorImageService;

    @Override
    public PostPageResponseVO getPage(Long userId, Long authorId, Long postTabId, PostSearchType searchType, String keyword, int page, int size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "page, size는 1 이상이어야 합니다");
        }

        long offset = (long) (page - 1) * size;

        String word = keyword == null ? "" : keyword.trim();
        PostSearchType type = searchType == null ? PostSearchType.TITLE_CONTENT : searchType;

        // 사용자명은 완전 일치(=)라 이스케이프하면 안 된다
        if (!word.isEmpty() && type != PostSearchType.AUTHOR) {
            word = word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        }

        String searchWord = word.isEmpty() ? null : word;
        long totalCount = postMapper.countAll(authorId, postTabId, type, searchWord);
        List<PostVO> items = postMapper.selectPage(userId, authorId, postTabId, type, searchWord, offset, size);

        for (PostVO item : items) {
            if (item.getStatus() != PostStatus.NORMAL) {
                hideContent(item);
            }
        }

        // 검색, 작성자로 거를 때는 강조 게시글도 items 안에 일반 글처럼 나온다
        List<PostVO> highlights = searchWord == null && authorId == null ? postMapper.selectHighlights(userId) : new ArrayList<>();

        return new PostPageResponseVO(highlights, items, page, size, totalCount);
    }

    @Override
    public List<PostVO> getRecentByUser(Long userId, Long targetUserId, int size) {
        if (size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "size는 1 이상이어야 합니다");
        }

        return postMapper.selectRecentByUser(userId, targetUserId, size);
    }

    @Override
    @Transactional
    public PostVO getDetail(Long userId, Long postId) {
        PostVO post = postMapper.selectById(userId, postId);

        if (post == null || post.getStatus() != PostStatus.NORMAL) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        postMapper.increaseViewCount(postId);
        post.setViewCount(post.getViewCount() + 1);

        return post;
    }

    @Override
    @Transactional
    public PostVO create(Long userId, boolean admin, PostVO request) {
        PostTabVO tab = getTab(request.getPostTabId());

        if (PostTabCode.adminOnly(tab.getCode()) && !admin) {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }

        checkHighlight(admin, request.getHighlight());
        editorImageService.checkNoBase64(request.getContent());

        postMapper.insert(userId, tab.getPostTabId(), isTrue(request.getHighlight()), request.getTitle().trim(), request.getContent());

        Long postId = postMapper.selectLastInsertId();

        linkEditorImages(userId, postId, request.getContent());

        return postMapper.selectById(userId, postId);
    }

    @Override
    @Transactional
    public PostVO update(Long userId, boolean admin, Long postId, PostVO request) {
        PostVO post = checkOwner(userId, postId);

        checkHighlight(admin, request.getHighlight());
        checkTabMove(post.getPostTabId(), request.getPostTabId());
        editorImageService.checkNoBase64(request.getContent());

        // 관리자가 아니면 NULL을 넘겨 강조 값을 그대로 둔다
        Boolean highlight = admin ? isTrue(request.getHighlight()) : null;

        postMapper.update(userId, postId, request.getPostTabId(), highlight, request.getTitle().trim(), request.getContent());
        postEditorImageMapMapper.deleteByPost(userId, postId);
        linkEditorImages(userId, postId, request.getContent());

        return postMapper.selectById(userId, postId);
    }

    @Override
    @Transactional
    public void delete(Long userId, boolean admin, Long postId) {
        PostVO post = checkNormal(postId);

        if (post.getUserId().equals(userId)) {
            postMapper.softDelete(userId, postId);
        } else if (admin) {
            postMapper.adminDelete(postId);
        } else {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }
    }

    @Override
    @Transactional
    public void withdrawByUser(Long userId) {
        postMapper.withdrawByUser(userId);
    }

    /* 없거나 삭제, 탈퇴한 글은 404. 확인한 글(소유자, 상태, 탭)을 돌려준다 */
    private PostVO checkNormal(Long postId) {
        PostVO post = postMapper.selectOwnerAndStatus(postId);

        if (post == null || post.getStatus() != PostStatus.NORMAL) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return post;
    }

    /* 없거나 삭제, 탈퇴한 글은 404, 남의 글은 403. 확인한 글(소유자, 상태, 탭)을 돌려준다 */
    private PostVO checkOwner(Long userId, Long postId) {
        PostVO post = checkNormal(postId);

        if (!post.getUserId().equals(userId)) {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }

        return post;
    }

    /* 강조(true)는 관리자만 보낼 수 있다. 아니면 403 */
    private void checkHighlight(boolean admin, Boolean highlight) {
        if (isTrue(highlight) && !admin) {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }
    }

    // 요청에서 빠진 highlight는 false로 본다
    private boolean isTrue(Boolean highlight) {
        return highlight != null && highlight;
    }

    /* 없는 탭은 404 */
    private PostTabVO getTab(Long postTabId) {
        PostTabVO tab = postTabMapper.selectById(postTabId);

        if (tab == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return tab;
    }

    /* 탭을 바꿀 때만 확인한다. 옮길 수 없는 탭(공지, 템플릿 신청)으로, 또는 그 탭에서 옮기면 400 */
    private void checkTabMove(Long fromPostTabId, Long toPostTabId) {
        if (fromPostTabId.equals(toPostTabId)) {
            return;
        }

        PostTabVO from = getTab(fromPostTabId);
        PostTabVO to = getTab(toPostTabId);

        if (!PostTabCode.movable(from.getCode()) || !PostTabCode.movable(to.getCode())) {
            throw new BusinessException(GlobalExceptionCode.POST_TAB_NOT_MOVABLE);
        }
    }

    /* 삭제(본인, 관리자), 탈퇴한 글은 응답에 내용이 나가지 않게 postId, status, createdAt만 남긴다 */
    private void hideContent(PostVO post) {
        post.setUserId(null);
        post.setPostTabId(null);
        post.setPostTabName(null);
        post.setHighlight(null);
        post.setTitle(null);
        post.setAuthorName(null);
        post.setAuthorThumbnailUrl(null);
        post.setAuthorAdmin(null);
        post.setViewCount(null);
        post.setCommentCount(null);
        post.setMine(null);
    }

    /* 본문에 쓰인 에디터 이미지를 이 글에 연결한다. 업로드 경로가 정확히 같은 이미지만 연결하고 외부 주소는 무시한다 */
    private void linkEditorImages(Long userId, Long postId, String content) {
        List<String> filePaths = editorImageService.extractFilePaths(content);

        if (!filePaths.isEmpty()) {
            postEditorImageMapMapper.insertAllByFilePaths(userId, postId, filePaths);
        }
    }
}
