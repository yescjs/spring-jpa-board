package com.example.board.domain.post;

import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// WHY @DataJpaTest: JPA 관련 빈만 로드하는 슬라이스 테스트.
// Repository, EntityManager, DataSource 등만 주입되며 Controller/Service 등은 로드되지 않음 → 빠름.
// 각 테스트 메서드에 @Transactional이 자동 적용되어 실행 후 롤백 → 테스트 간 격리 보장.
// WHY @ActiveProfiles("test"): src/test/resources/application-test.yml 설정 활성화 → H2 사용.
@DataJpaTest
@ActiveProfiles("test")
class PostRepositoryTest {

    @Autowired
    PostRepository postRepository;

    @Autowired
    UserRepository userRepository;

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
}
