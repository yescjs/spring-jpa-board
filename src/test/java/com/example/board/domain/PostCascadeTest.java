package com.example.board.domain;

import com.example.board.domain.comment.Comment;
import com.example.board.domain.comment.CommentRepository;
import com.example.board.domain.post.Post;
import com.example.board.domain.post.PostRepository;
import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import com.example.board.config.QuerydslConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PostCascadeTest {

    @Autowired PostRepository postRepository;
    @Autowired CommentRepository commentRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager entityManager;

    private User user;
    private Post post;
    private Comment comment;

    @BeforeEach
    void setUp() {
        user = userRepository.save(new User("tester", "test@test.com"));
        post = postRepository.save(new Post("제목", "내용", user));
        comment = commentRepository.save(new Comment("댓글", post, user));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("CascadeType.ALL: Post 삭제 시 Comment도 자동 삭제")
    void cascade_post삭제시_comment도_삭제() {
        // given
        assertThat(commentRepository.count()).isEqualTo(1);

        // when: Post를 삭제하면 CascadeType.ALL에 의해 Comment도 함께 삭제
        // WHY: CascadeType.ALL에는 REMOVE가 포함되어 있으므로
        // 부모(Post) 삭제 시 자식(Comment)에 DELETE가 전파됨.
        Post foundPost = postRepository.findById(post.getId()).orElseThrow();
        postRepository.delete(foundPost);
        entityManager.flush();

        // then
        assertThat(commentRepository.count()).isEqualTo(0);
    }

    @Test
    @DisplayName("orphanRemoval: 컬렉션에서 Comment 제거 시 DB에서도 삭제")
    void orphanRemoval_컬렉션에서_제거시_DB삭제() {
        // given
        assertThat(commentRepository.count()).isEqualTo(1);

        // when: Post의 comments 컬렉션에서 Comment를 제거
        // WHY orphanRemoval = true: 부모 컬렉션에서 빠진 자식은 "고아"로 간주되어
        // flush 시점에 DELETE 쿼리가 자동 발생.
        // orphanRemoval이 false면 컬렉션에서 제거해도 DB에는 Comment가 남아있음.
        Post foundPost = postRepository.findById(post.getId()).orElseThrow();
        foundPost.getComments().clear();  // 컬렉션에서 모든 댓글 제거
        entityManager.flush();

        // then: DB에서도 Comment가 삭제됨
        assertThat(commentRepository.count()).isEqualTo(0);
    }

    @Test
    @DisplayName("Post 삭제 없이 Comment만 컬렉션에서 제거해도 DB 반영 확인")
    void orphanRemoval_post는_유지_comment만_삭제() {
        // given
        assertThat(postRepository.count()).isEqualTo(1);
        assertThat(commentRepository.count()).isEqualTo(1);

        // when: Post는 살아있고, 댓글만 컬렉션에서 제거
        // WHY: CascadeType.REMOVE와의 핵심 차이점.
        // REMOVE는 "부모 삭제 시 자식 삭제"만 가능.
        // orphanRemoval은 "부모가 살아있어도, 컬렉션에서 빠진 자식은 삭제".
        Post foundPost = postRepository.findById(post.getId()).orElseThrow();
        foundPost.getComments().remove(0);
        entityManager.flush();
        entityManager.clear();

        // then: Post는 존재, Comment는 삭제
        assertThat(postRepository.count()).isEqualTo(1);
        assertThat(commentRepository.count()).isEqualTo(0);
    }
}
