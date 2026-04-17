package com.example.board.domain.post;

import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.board.config.QuerydslConfig;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// WHY @DataJpaTest: JPA 관련 빈만 로드하는 슬라이스 테스트.
// Repository, EntityManager, DataSource 등만 주입되며 Controller/Service 등은 로드되지 않음 → 빠름.
// 각 테스트 메서드에 @Transactional이 자동 적용되어 실행 후 롤백 → 테스트 간 격리 보장.
// WHY @ActiveProfiles("test"): src/test/resources/application-test.yml 설정 활성화 → H2 사용.
@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PostRepositoryTest {

    @Autowired
    PostRepository postRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    EntityManager entityManager;

    @Test
    @DisplayName("fetchJoin으로 게시글과 작성자를 한 번에 조회한다")
    void fetchJoin으로_게시글과_작성자를_한번에_조회() {
        // given
        User user = userRepository.save(new User("tester", "test@example.com"));
        postRepository.save(new Post("제목1", "내용1", user));
        postRepository.save(new Post("제목2", "내용2", user));

        // WHY: 영속성 컨텍스트를 비워야 fetch join 효과를 정확히 확인 가능.
        // 안 비우면 1차 캐시에서 User를 반환해 추가 쿼리가 안 나가므로 테스트 의미가 희석됨.
        entityManager.flush();
        entityManager.clear();

        // when
        List<Post> posts = postRepository.findAllWithUser();

        // then
        assertThat(posts).hasSize(2);
        // WHY: fetch join 덕분에 이 시점에 LAZY 프록시가 아닌 실제 User 객체가 채워져 있음.
        // 추가 SELECT 쿼리 없이 바로 username 접근 가능.
        assertThat(posts.get(0).getUser().getUsername()).isEqualTo("tester");
    }

    @Test
    @DisplayName("게시글 저장 후 findAll로 조회 시 저장한 내용이 반환된다")
    void 게시글_저장_후_조회_성공() {
        // given
        User user = userRepository.save(new User("tester", "test@example.com"));
        postRepository.save(new Post("제목", "내용", user));

        // when
        List<Post> posts = postRepository.findAll();

        // then
        assertThat(posts).hasSize(1);
        assertThat(posts.get(0).getTitle()).isEqualTo("제목");
        assertThat(posts.get(0).getContent()).isEqualTo("내용");
        // WHY: LAZY 로딩이므로 user 접근 시 추가 쿼리 발생 (단일 엔티티라 N+1 아님)
        assertThat(posts.get(0).getUser().getUsername()).isEqualTo("tester");
    }

    @Test
    @DisplayName("존재하지 않는 ID 조회 시 빈 Optional 반환")
    void 존재하지_않는_ID_조회시_빈값_반환() {
        // when
        var result = postRepository.findById(999L);

        // then
        // WHY: JPA의 findById는 없으면 Optional.empty() 반환 (예외 아님).
        // 예외를 던지는 것은 Service 계층(orElseThrow)의 책임.
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("게시글 삭제 후 조회 시 빈 Optional 반환")
    void 게시글_삭제_후_조회시_빈값_반환() {
        // given
        User user = userRepository.save(new User("tester", "test@example.com"));
        Post post = postRepository.save(new Post("삭제 테스트", "내용", user));

        // when
        postRepository.deleteById(post.getId());
        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(postRepository.findById(post.getId())).isEmpty();
    }
}
