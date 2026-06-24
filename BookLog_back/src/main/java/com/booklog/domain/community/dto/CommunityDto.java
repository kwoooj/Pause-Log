package com.booklog.domain.community.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

public class CommunityDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "댓글 작성 요청")
    public static class CommentRequest {
        @NotBlank(message = "댓글 내용은 필수입니다.")
        private String content;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "댓글 응답")
    public static class CommentResponse {
        private Integer commentId;
        private String userId;
        private String nickname;
        private String content;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "좋아요 상태 응답")
    public static class LikeResponse {
        private boolean isLiked;
        private int totalCount;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "포함 유사도 기반 유사 기록 매칭 응답")
    public static class MatchResponse {
        private Integer matchId;
        private Integer matchedLogId;
        private String matchedUserId;
        private String matchedNickname;
        private String matchedQuotedText;
        private String matchedComment;
        private Double similarityScore;
        /*
         * 역할: 유사 기록 카드에서 상세 페이지로 이동하지 않아도 좋아요와 댓글 상태를 바로 표시한다.
         */
        private Integer likes;
        private Integer commentsCount;
        private Boolean isLiked;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "내 댓글 히스토리 응답")
    public static class MyCommentResponse {
        private Integer commentId;
        private Integer logId;
        private String isbn;
        private String bookTitle;
        private Integer pageNum;
        private String content;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "내 좋아요 히스토리 응답")
    public static class MyLikeResponse {
        private Integer logId;
        private String isbn;
        private String bookTitle;
        private Integer pageNum;
        private String quotedText;
        private LocalDateTime createdAt;
    }

    /*
     * 역할: 최근 7일 좋아요 수 Top 5 문장에 필요한 도서·작성자·인용구 정보를 한 번에 전달한다.
     */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "이주의 문장 응답")
    public static class WeeklyQuoteResponse {
        @Schema(description = "로그 ID")
        private Integer logId;
    
        @Schema(description = "도서 ISBN")
        private String isbn;
    
        @Schema(description = "도서 제목")
        private String bookTitle;
    
        @Schema(description = "도서 저자")
        private String bookAuthor;
    
        @Schema(description = "로그 작성자 닉네임")
        private String nickname;
    
        @Schema(description = "인용구")
        private String quotedText;
    
        @Schema(description = "작성자 감상")
        private String comment;
    
        @Schema(description = "최근 7일 좋아요 수")
        private Long likeCount;
    }
}
