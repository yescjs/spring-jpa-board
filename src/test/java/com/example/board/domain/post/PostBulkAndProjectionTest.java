package com.example.board.domain.post;

import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import com.example.board.dto.PostListDto;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.board.config.QuerydslConfig;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PostBulkAndProjectionTest {

    @Autowired PostRepository postRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager entityManager;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(new User("tester", "test@test.com"));
        Post post1 = postRepository.save(new Post("제목1", "내용1", user));
        Post post2 = postRepository.save(new Post("제목2", "내용2", user));
        entityManager.flush();

        // viewCount를 수동으로 설정 (Dirty Checking)
        entityManager.createNativeQuery("UPDATE posts SET view_count = 100 WHERE id = :id")
                .setParameter("id", post1.getId()).executeUpdate();
        entityManager.createNativeQuery("UPDATE posts SET view_count = 200 WHERE id = :id")
                .setParameter("id", post2.getId()).executeUpdate();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("벌크 연산: 모든 게시글의 viewCount를 0으로 초기화")
    void 벌크_viewCount_초기화() {
        // when: 벌크 UPDATE 실행
        // WHY: resetAllViewCounts()는 @Modifying(clearAutomatically = true)
        // DB의 모든 posts.view_count를 0으로 SET → 영향받은 행 수 반환.
        // clearAutomatically=true이므로 자동으로 영속성 컨텍스트 clear → 다음 조회는 DB 최신값.
        int updatedCount = postRepository.resetAllViewCounts();

        // then
        assertThat(updatedCount).isEqualTo(2);

        // WHY: clearAutomatically 덕분에 findAll()이 DB에서 최신값(0)을 가져옴.
        // clear 없이 조회하면 1차 캐시의 옛날 값(100, 200)이 반환될 수 있음.
        List<Post> posts = postRepository.findAll();
        assertThat(posts).allSatisfy(post ->
                assertThat(post.getViewCount()).isEqualTo(0));
    }

    @Test
    @DisplayName("DTO Projection: Entity 대신 필요한 필드만 SELECT")
    void dto_projection_필요한_필드만_조회() {
        // when: JPQL new 생성자 방식으로 DTO 직접 조회
        // WHY: SELECT new PostListDto(p.id, p.title, p.user.username)
        // Entity 전체를 영속성 컨텍스트에 올리지 않고, 3개 필드만 DB에서 가져옴.
        // → 메모리 사용↓, 불필요한 컬럼 전송↓, Dirty Checking 대상 아님 → 성능↑
        List<PostListDto> dtos = postRepository.findAllAsDto();

        // then
        assertThat(dtos).hasSize(2);
        assertThat(dtos.get(0).getTitle()).isNotNull();
        assertThat(dtos.get(0).getAuthorName()).isEqualTo("tester");
        // WHY: DTO이므로 Entity가 아님 → 영속성 컨텍스트에 관리되지 않음
        // → Dirty Checking 없음, LAZY 프록시 없음
    }
}
