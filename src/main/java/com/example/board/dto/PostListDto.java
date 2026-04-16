package com.example.board.dto;

import com.example.board.domain.post.Post;
import lombok.Getter;

@Getter
public class PostListDto {

    private final Long id;
    private final String title;
    private final String authorName;

    public PostListDto(Long id, String title, String authorName) {
        this.id = id;
        this.title = title;
        this.authorName = authorName;
    }

    // WHY: post.getUser().getUsername() 호출이 N+1의 트리거.
    // Post가 LAZY로 User를 참조하므로, getUser() 시점에 프록시가 SELECT 쿼리를 발생시킴.
    // 50개의 Post를 순회하면 getUser()가 50번 호출 → SELECT users WHERE id=? 가 50번 실행.
    public static PostListDto from(Post post) {
        return new PostListDto(
                post.getId(),
                post.getTitle(),
                post.getUser().getUsername()  // ← N+1 발생 지점
        );
    }
}
