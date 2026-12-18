package com.jong.mikumikureservationbackend.service.post.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.PostStatus;
import com.jong.mikumikureservationbackend.common.constant.PostTabCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.post.PostCommentImageMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostCommentMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostMapper;
import com.jong.mikumikureservationbackend.mapper.post.PostTabMapper;
import com.jong.mikumikureservationbackend.mapper.user.UserMapper;
import com.jong.mikumikureservationbackend.service.notification.NotificationService;
import com.jong.mikumikureservationbackend.service.post.PostCommentService;
import com.jong.mikumikureservationbackend.vo.post.PostCommentImageVO;
import com.jong.mikumikureservationbackend.vo.post.PostCommentVO;
import com.jong.mikumikureservationbackend.vo.post.PostVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostCommentServiceImpl implements PostCommentService {

    private final PostCommentMapper postCommentMapper;
    private final PostCommentImageMapper postCommentImageMapper;
    private final PostMapper postMapper;
    private final PostTabMapper postTabMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Override
    public List<PostCommentVO> getList(Long userId, Long postId) {
        checkPostExists(postId);

        List<PostCommentVO> comments = postCommentMapper.selectByPost(userId, postId);
        Map<Long, PostCommentVO> commentById = new HashMap<>();
        List<PostCommentVO> topLevel = new ArrayList<>();

        for (PostCommentVO comment : comments) {
            comment.setReplies(new ArrayList<>());
            commentById.put(comment.getPostCommentId(), comment);
        }

        attachImages(comments);

        for (PostCommentVO comment : comments) {
            if (comment.getParentPostCommentId() == null) {
                topLevel.add(comment);
            } else {
                commentById.get(comment.getParentPostCommentId()).getReplies().add(comment);
            }
            if (comment.getStatus() != PostStatus.NORMAL) {
                hideContent(comment);
            }
        }

        return topLevel;
    }

    @Override
    public List<PostCommentVO> getRecentByUser(Long targetUserId, int size) {
        if (size < 1) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "size는 1 이상이어야 합니다");
        }

        return postCommentMapper.selectRecentByUser(targetUserId, size);
    }

    @Override
    @Transactional
    public PostCommentVO create(Long userId, Long postId, PostCommentVO request) {
        PostVO post = checkPostExists(postId);

        checkParentAndMention(postId, request.getParentPostCommentId(), request.getMentionUserId());

        List<Long> imageIds = distinct(request.getPostCommentImageIds());
        String content = normalizeContent(request.getContent(), imageIds);

        postCommentMapper.insert(userId, postId, request.getParentPostCommentId(), request.getMentionUserId(), content);

        Long postCommentId = postCommentMapper.selectLastInsertId();

        attachImageIds(userId, postCommentId, imageIds);
        notificationService.createCommentMention(request.getMentionUserId(), userId, postId, postCommentId);

        // 답글은 댓글 작성자에게 다는 것이라 글쓴이에게는 알리지 않는다(멘션 알림만)
        if (request.getParentPostCommentId() == null) {
            PostTabCode tabCode = postTabMapper.selectById(post.getPostTabId()).getCode();

            notificationService.createPostComment(post.getUserId(), userId, postId, postCommentId, PostTabCode.commentNotificationType(tabCode));
        }

        return getOne(userId, postCommentId);
    }

    @Override
    @Transactional
    public PostCommentVO update(Long userId, Long postCommentId, PostCommentVO request) {
        checkOwner(userId, postCommentId);

        List<Long> imageIds = distinct(request.getPostCommentImageIds());
        String content = normalizeContent(request.getContent(), imageIds);

        postCommentMapper.update(userId, postCommentId, content);
        postCommentImageMapper.detachAllByComment(userId, postCommentId);
        attachImageIds(userId, postCommentId, imageIds);

        return getOne(userId, postCommentId);
    }

    @Override
    @Transactional
    public void delete(Long userId, boolean admin, Long postCommentId) {
        PostCommentVO comment = checkNormal(postCommentId);

        if (comment.getUserId().equals(userId)) {
            postCommentMapper.softDelete(userId, postCommentId);
        } else if (admin) {
            postCommentMapper.adminDelete(postCommentId);
        } else {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }
    }

    @Override
    @Transactional
    public void withdrawByUser(Long userId) {
        postCommentMapper.withdrawByUser(userId);
    }

    /* 없거나 삭제, 탈퇴한 글은 404. 확인한 글(소유자, 상태, 탭)을 돌려준다 */
    private PostVO checkPostExists(Long postId) {
        PostVO post = postMapper.selectOwnerAndStatus(postId);

        if (post == null || post.getStatus() != PostStatus.NORMAL) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return post;
    }

    /* 없거나 삭제, 탈퇴한 댓글은 404. 확인한 댓글(소유자, 상태)을 돌려준다 */
    private PostCommentVO checkNormal(Long postCommentId) {
        PostCommentVO comment = postCommentMapper.selectBrief(postCommentId);

        if (comment == null || comment.getStatus() != PostStatus.NORMAL) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return comment;
    }

    /* 없거나 삭제, 탈퇴한 댓글은 404, 남의 댓글은 403 */
    private void checkOwner(Long userId, Long postCommentId) {
        PostCommentVO comment = checkNormal(postCommentId);

        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(GlobalExceptionCode.FORBIDDEN);
        }
    }

    /* 답글의 부모는 이 글의 최상위 댓글이어야 한다(부모가 삭제된 상태여도 된다). 멘션은 답글에만 쓰고 대상은 활성 사용자여야 한다 */
    private void checkParentAndMention(Long postId, Long parentPostCommentId, Long mentionUserId) {
        if (parentPostCommentId == null) {
            if (mentionUserId != null) {
                throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "mentionUserId는 답글에만 쓸 수 있습니다");
            }

            return;
        }

        PostCommentVO parent = postCommentMapper.selectBrief(parentPostCommentId);

        if (parent == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }
        if (!parent.getPostId().equals(postId) || parent.getParentPostCommentId() != null) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST,
                    "parentPostCommentId는 이 글의 최상위 댓글이어야 합니다");
        }
        if (mentionUserId != null && userMapper.selectById(mentionUserId) == null) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "mentionUserId에 해당하는 사용자가 없습니다");
        }
    }

    /* 배열 순서대로 1, 2번으로 연결한다. 내가 올리지 않았거나 이미 다른 댓글에 쓰인 이미지면 404(전체 롤백) */
    private void attachImageIds(Long userId, Long postCommentId, List<Long> imageIds) {
        for (int i = 0; i < imageIds.size(); i++) {
            if (postCommentImageMapper.attach(userId, imageIds.get(i), postCommentId, i + 1) == 0) {
                throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
            }
        }
    }

    private PostCommentVO getOne(Long userId, Long postCommentId) {
        PostCommentVO comment = postCommentMapper.selectById(userId, postCommentId);

        comment.setReplies(new ArrayList<>());
        attachImages(Collections.singletonList(comment));

        return comment;
    }

    /* 정상 댓글의 이미지를 한 번에 조회해서 붙인다(없으면 빈 배열) */
    private void attachImages(List<PostCommentVO> comments) {
        List<Long> commentIds = new ArrayList<>();

        for (PostCommentVO comment : comments) {
            if (comment.getStatus() == PostStatus.NORMAL) {
                commentIds.add(comment.getPostCommentId());
                comment.setImages(new ArrayList<>());
            }
        }
        if (commentIds.isEmpty()) {
            return;
        }

        Map<Long, PostCommentVO> commentById = new HashMap<>();

        for (PostCommentVO comment : comments) {
            commentById.put(comment.getPostCommentId(), comment);
        }
        for (PostCommentImageVO image : postCommentImageMapper.selectByCommentIds(commentIds)) {
            commentById.get(image.getPostCommentId()).getImages().add(image);
            image.setPostCommentId(null);
        }
    }

    /* 삭제(본인, 관리자), 탈퇴한 댓글은 응답에 내용이 나가지 않게 postCommentId, parentPostCommentId, status, createdAt, replies만 남긴다 */
    private void hideContent(PostCommentVO comment) {
        comment.setUserId(null);
        comment.setAuthorName(null);
        comment.setAuthorThumbnailUrl(null);
        comment.setAuthorAdmin(null);
        comment.setMentionUserId(null);
        comment.setMentionUserName(null);
        comment.setContent(null);
        comment.setUpdatedAt(null);
        comment.setMine(null);
        comment.setImages(null);
    }

    // 내용은 비어도 이미지가 있으면 되고, 빈 내용은 NULL로 통일한다
    private String normalizeContent(String content, List<Long> imageIds) {
        String trimmed = content == null ? null : content.trim();

        if (trimmed != null && trimmed.isEmpty()) {
            trimmed = null;
        }

        if (trimmed == null && imageIds.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.VALIDATION_FAILED, "내용이나 이미지 중 하나는 있어야 합니다");
        }

        return trimmed;
    }

    private List<Long> distinct(List<Long> ids) {
        if (ids == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(new LinkedHashSet<>(ids));
    }
}
