package com.example.board.domain.post;

import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.board.config.QuerydslConfig;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PostConcurrencyTest {

    @Autowired PostRepository postRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager entityManager;

    @Test
    @DisplayName("@Version: 저장 시 version=0, 수정마다 자동 증가")
    void version_자동증가() {
        // given
        User user = userRepository.save(new User("tester", "test@test.com"));
        Post post = postRepository.save(new Post("제목", "내용", user));
        entityManager.flush();

        // then: 최초 저장 시 version = 0
        // WHY: @Version 필드는 JPA가 자동으로 0으로 초기화하고,
        // 매 UPDATE마다 version = version + 1로 증가시킴.
        assertThat(post.getVersion()).isEqualTo(0L);

        // when: Dirty Checking으로 수정 → flush
        post.updateTitle("수정된 제목");
        entityManager.flush();

        // then: version이 1로 증가
        assertThat(post.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("@Version: 다른 트랜잭션이 먼저 수정하면 OptimisticLockException 발생")
    void version_충돌시_예외발생() {
        // given: Post 저장 (version=0)
        User user = userRepository.save(new User("tester", "test@test.com"));
        Post post = postRepository.save(new Post("제목", "내용", user));
        entityManager.flush();

        // 현재 영속 상태의 post (version=0)
        Long postId = post.getId();

        // when: 다른 트랜잭션이 먼저 수정한 상황을 시뮬레이션
        // WHY: JPQL UPDATE는 영속성 컨텍스트를 우회하므로,
        // DB의 version은 1로 올라가지만, 메모리의 post 객체는 version=0 그대로.
        // 이 불일치가 실제 동시 수정 상황을 재현함.
        entityManager.createNativeQuery(
                "UPDATE posts SET title = '다른사람이 수정', version = version + 1 WHERE id = :id")
                .setParameter("id", postId)
                .executeUpdate();

        // then: 영속 상태의 post(version=0)를 수정 후 flush → DB의 version(1)과 불일치 → 예외
        // WHY: JPA가 생성하는 UPDATE SQL:
        // UPDATE posts SET title=?, version=1 WHERE id=? AND version=0
        // DB에서 version이 이미 1이므로 WHERE 조건 불일치 → 영향 행 0개 → OptimisticLockException
        post.updateTitle("내가 수정");

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(OptimisticLockException.class);
    }
}
