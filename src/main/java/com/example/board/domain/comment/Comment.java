package com.example.board.domain.comment;

import com.example.board.domain.post.Post;
import com.example.board.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
@Getter
@NoArgsConstructor
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String content;
    private LocalDateTime createdAt;

    // WHY: Comment가 Post에 속하므로 @ManyToOne. LAZY로 지연 로딩.
    // 이 필드가 FK(post_id)를 소유 → Comment가 Post-Comment 관계의 연관관계 주인.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Post post;

    // WHY: 댓글 작성자 역시 @ManyToOne + LAZY.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    public Comment(String content, Post post, User user) {
        this.content = content;
        this.post = post;
        this.user = user;
        this.createdAt = LocalDateTime.now();
    }
}
