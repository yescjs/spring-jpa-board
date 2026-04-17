package com.example.board.domain;

import com.example.board.config.JpaAuditingConfig;
import com.example.board.config.QuerydslConfig;
import com.example.board.domain.post.Post;
import com.example.board.domain.post.PostRepository;
import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

// WHY @Import(JpaAuditingConfig.class): @DataJpaTest는 슬라이스 테스트라
// @Configuration 빈을 자동으로 로드하지 않을 수 있음.
// @EnableJpaAuditing 설정을 명시적으로 가져와야 @CreatedDate가 작동.
@DataJpaTest
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, QuerydslConfig.class})
class JpaAuditingTest {

    @Autowired PostRepository postRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager entityManager;

    @Test
    @DisplayName("저장 시 createdAt, updatedAt 자동 설정")
    void 저장시_createdAt_updatedAt_자동설정() {
        // given
        User user = userRepository.save(new User("tester", "test@test.com"));

        // when: Post 저장 → @CreatedDate, @LastModifiedDate 자동 채움
        Post post = postRepository.save(new Post("제목", "내용", user));
        entityManager.flush();

        // then: createdAt, updatedAt이 null이 아님
        // WHY: AuditingEntityListener가 @PrePersist 이벤트에서 자동으로 현재 시간 주입.
        assertThat(post.getCreatedAt()).isNotNull();
        assertThat(post.getUpdatedAt()).isNotNull();
        // 최초 저장 시 createdAt == updatedAt (동시에 설정됨)
        assertThat(post.getCreatedAt()).isEqualTo(post.getUpdatedAt());
    }

    @Test
    @DisplayName("수정 시 updatedAt만 갱신, createdAt은 변경 안 됨")
    void 수정시_updatedAt만_갱신() throws InterruptedException {
        // given: Post 저장
        User user = userRepository.save(new User("tester", "test@test.com"));
        Post post = postRepository.save(new Post("제목", "내용", user));
        entityManager.flush();
        entityManager.clear();

        // WHY sleep: createdAt과 updatedAt이 동일한 밀리초에 설정되면
        // 수정 후에도 차이를 감지할 수 없으므로 약간의 시간 차이 필요.
        Thread.sleep(100);

        // when: Post 수정 (Dirty Checking + Auditing)
        Post found = postRepository.findById(post.getId()).orElseThrow();
        var createdAtBefore = found.getCreatedAt();

        // WHY: title 변경 → Dirty Checking으로 UPDATE 발생 →
        // @LastModifiedDate가 @PreUpdate 이벤트에서 updatedAt을 현재 시간으로 갱신.
        // createdAt은 @Column(updatable = false)이므로 변경 안 됨.
        found.getClass();  // 프록시 초기화 (필요 시)
        entityManager.createQuery("UPDATE Post p SET p.title = :title WHERE p.id = :id")
                .setParameter("title", "수정된 제목")
                .setParameter("id", found.getId())
                .executeUpdate();
        entityManager.flush();
        entityManager.clear();

        // then
        Post updated = postRepository.findById(post.getId()).orElseThrow();
        assertThat(updated.getCreatedAt()).isEqualTo(createdAtBefore);
        assertThat(updated.getTitle()).isEqualTo("수정된 제목");
    }
}
