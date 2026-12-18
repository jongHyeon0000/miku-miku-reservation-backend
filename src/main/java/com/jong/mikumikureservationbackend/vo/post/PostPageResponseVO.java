package com.jong.mikumikureservationbackend.vo.post;

import com.jong.mikumikureservationbackend.vo.common.PageResponseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 커뮤니티 글 목록 응답. 공통 페이지 응답에 강조 게시글(highlights)만 더한다.
 */
@Schema(description = "커뮤니티 글 목록 응답. 페이지 필드는 강조 게시글을 뺀 글 기준이다")
@Getter
@Setter
@NoArgsConstructor
public class PostPageResponseVO extends PageResponseVO<PostVO> {

    /** [response] 강조 게시글 전체 (정상 글만, 최신순). 검색, 작성자로 거를 때는 빈 배열 */
    @Schema(description = "강조 게시글 전체 (탭과 상관없이 정상 글만, 최신순, 매 페이지 같은 값). 없거나 keyword, authorId로 거를 때는 빈 배열")
    private List<PostVO> highlights;

    public PostPageResponseVO(List<PostVO> highlights, List<PostVO> items, int page, int size, long totalCount) {
        super(items, page, size, totalCount);
        this.highlights = highlights;
    }
}
