package com.example.board.domain.post;

import com.example.board.config.QuerydslConfig;
import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import com.example.board.dto.PostSearchCondition;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// WHY @Import(QuerydslConfig.class): @DataJpaTest는 JPAQueryFactory 빈을 자동 로드하지 않음.
// QuerydslConfig에서 등록한 JPAQueryFactory를 테스트 컨텍스트에 명시적으로 추가.
@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PostRepositoryCustomTest {

    @Autowired PostRepository postRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager entityManager;

    @BeforeEach
    void setUp() {
        User alice = userRepository.save(new User("alice", "alice@test.com"));
        User bob = userRepository.save(new User("bob", "bob@test.com"));

        postRepository.save(new Post("Spring JPA 입문", "내용1", alice));
        postRepository.save(new Post("Spring Boot 활용", "내용2", alice));
        postRepository.save(new Post("Redis 캐싱 전략", "내용3", bob));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("제목으로 검색: 'Spring' 포함 → 2건")
    void 제목검색() {
        PostSearchCondition condition = new PostSearchCondition();
        condition.setTitle("Spring");

        List<Post> result = postRepository.search(condition);

        // WHY: containsIgnoreCase("Spring") → "Spring JPA 입문", "Spring Boot 활용" 매칭
        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("작성자로 검색: 'bob' → 1건")
    void 작성자검색() {
        PostSearchCondition condition = new PostSearchCondition();
        condition.setAuthorName("bob");

        List<Post> result = postRepository.search(condition);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Redis 캐싱 전략");
    }

    @Test
    @DisplayName("제목 + 작성자 복합 검색")
    void 복합검색() {
        PostSearchCondition condition = new PostSearchCondition();
        condition.setTitle("Spring");
        condition.setAuthorName("alice");

        List<Post> result = postRepository.search(condition);

        // WHY: title LIKE '%Spring%' AND username = 'alice' → 2건
        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("조건 없으면 전체 조회")
    void 조건없음_전체조회() {
        PostSearchCondition condition = new PostSearchCondition();

        List<Post> result = postRepository.search(condition);

        // WHY: BooleanExpression이 모두 null → where 절 조건 없음 → 전체 반환
        assertThat(result).hasSize(3);
    }
}
