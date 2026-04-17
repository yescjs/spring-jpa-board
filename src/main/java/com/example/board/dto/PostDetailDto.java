package com.example.board.dto;

import com.example.board.domain.post.Post;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

// WHY Serializable: Redis에 객체를 저장하려면 직렬화가 필요.
// GenericJackson2JsonRedisSerializer는 JSON으로 변환하지만,
// Spring Cache가 내부적으로 Serializable 체크를 할 수 있으므로 명시.
// WHY @NoArgsConstructor: Jackson이 JSON → 객체로 역직렬화할 때 기본 생성자가 필요.
@Getter
@NoArgsConstructor
public class PostDetailDto implements Serializable {

    private Long id;
    private String title;
    private String content;
    private String authorName;
    private int viewCount;
    private LocalDateTime createdAt;

    public PostDetailDto(Long id, String title, String content,
                         String authorName, int viewCount, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.authorName = authorName;
        this.viewCount = viewCount;
        this.createdAt = createdAt;
    }

    public static PostDetailDto from(Post post) {
        return new PostDetailDto(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getUser().getUsername(),
                post.getViewCount(),
                post.getCreatedAt()
        );
    }
}
