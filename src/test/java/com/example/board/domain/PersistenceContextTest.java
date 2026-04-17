package com.example.board.domain;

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

import static org.assertj.core.api.Assertions.assertThat;

// WHY: 영속성 컨텍스트의 3가지 핵심 동작을 실제 SQL 로그로 검증하는 테스트.
// 면접에서 "영속성 컨텍스트가 뭔가요?"라는 질문에 코드로 설명할 수 있어야 한다.
@DataJpaTest
@ActiveProfiles("test")
@Import(QuerydslConfig.class)
class PersistenceContextTest {

    @Autowired
    UserRepository userRepository;

    @Autowired
    EntityManager entityManager;

    @Test
    @DisplayName("Dirty Checking: save() 없이 필드 변경만으로 UPDATE 쿼리 발생")
    void dirtyChecking_save없이_UPDATE_발생() {
        // given: User를 저장 → 영속 상태
        User user = userRepository.save(new User("before", "before@test.com"));
        Long userId = user.getId();

        // WHY flush: INSERT 쿼리를 즉시 DB에 반영하여 이후 UPDATE와 구분.
        // flush 없이도 커밋 시점에 INSERT+UPDATE가 한꺼번에 나가지만,
        // 테스트에서는 "UPDATE만 발생했는가"를 확인하기 위해 분리.
        entityManager.flush();

        // when: save() 호출 없이 setter만 호출
        // WHY: 영속 상태의 Entity는 영속성 컨텍스트가 "스냅샷"을 보관.
        // flush 시점에 현재 값과 스냅샷을 비교 → 변경된 필드가 있으면 UPDATE 쿼리 자동 생성.
        // 이것이 Dirty Checking (변경 감지).
        user = userRepository.findById(userId).orElseThrow();
        user.updateUsername("after");  // setter 호출만! save() 호출 안 함.

        entityManager.flush();  // 이 시점에 UPDATE 쿼리 발생
        entityManager.clear();  // 영속성 컨텍스트 비우고 DB에서 직접 조회

        // then: DB에 "after"로 변경되어 있어야 함
        User found = userRepository.findById(userId).orElseThrow();
        assertThat(found.getUsername()).isEqualTo("after");
    }

    @Test
    @DisplayName("1차 캐시 동일성: 같은 ID로 두 번 조회 시 동일 객체 반환")
    void 일차캐시_동일성_보장() {
        // given
        User user = userRepository.save(new User("tester", "test@test.com"));
        Long userId = user.getId();

        entityManager.flush();
        entityManager.clear();  // 1차 캐시 비움

        // when: 같은 ID로 두 번 조회
        // WHY: 첫 번째 findById → SELECT 쿼리 실행 → 결과를 1차 캐시에 저장.
        // 두 번째 findById → 1차 캐시에 이미 있으므로 SELECT 실행 안 함 → 같은 객체 반환.
        // 이것이 "1차 캐시의 동일성 보장" — 같은 트랜잭션 내에서 == 비교가 true.
        User first = userRepository.findById(userId).orElseThrow();
        User second = userRepository.findById(userId).orElseThrow();

        // then: 참조 동일성 (== ) 보장
        // WHY: DB에서 한 번만 조회하고, 두 번째는 1차 캐시에서 같은 인스턴스를 반환.
        // Java의 equals()가 아닌 == (참조 비교)에서도 true.
        assertThat(first == second).isTrue();
    }

    @Test
    @DisplayName("준영속 상태: clear() 후 다시 조회하면 다른 객체")
    void 준영속_상태_전이() {
        // given
        User user = userRepository.save(new User("tester", "test@test.com"));
        Long userId = user.getId();

        entityManager.flush();

        // when
        User beforeClear = userRepository.findById(userId).orElseThrow();

        // WHY em.clear(): 영속성 컨텍스트의 모든 Entity를 준영속 상태로 전환.
        // 준영속 = 더 이상 변경 감지(Dirty Checking)가 작동하지 않음.
        // 준영속 Entity의 필드를 바꿔도 DB에 반영 안 됨.
        entityManager.clear();

        User afterClear = userRepository.findById(userId).orElseThrow();

        // then: clear() 전후 객체는 다른 인스턴스
        // WHY: clear()로 1차 캐시가 비워졌으므로, 새로 SELECT 쿼리를 실행하여
        // 완전히 새로운 객체를 생성. 동일성 == 이 깨짐.
        assertThat(beforeClear == afterClear).isFalse();
        // 하지만 값은 같음 (같은 DB 행이므로)
        assertThat(beforeClear.getUsername()).isEqualTo(afterClear.getUsername());
    }
}
