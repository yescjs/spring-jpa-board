package com.example.board.domain.post;

import com.example.board.dto.PostListDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

// WHY PostRepositoryCustom 상속: Spring Data JPA의 Custom Repository 패턴.
// JpaRepository의 기본 CRUD + PostRepositoryCustom의 Querydsl 동적 쿼리를 하나의 인터페이스로 사용.
public interface PostRepository extends JpaRepository<Post, Long>, PostRepositoryCustom {

    // WHY JOIN FETCH: Post와 User를 단일 SQL JOIN으로 한 번에 조회.
    // LAZY 프록시 대신 실제 User 객체가 채워짐 → getUser() 시 추가 쿼리 0번.
    // 이것으로 N+1 문제 해결: 51회 → 1회.
    //
    // 생성되는 SQL:
    // SELECT p.*, u.* FROM posts p INNER JOIN users u ON u.id = p.user_id
    @Query("SELECT p FROM Post p JOIN FETCH p.user")
    List<Post> findAllWithUser();

    // WHY @Modifying: SELECT가 아닌 UPDATE/DELETE 쿼리임을 Spring Data JPA에 알림.
    // 이 어노테이션 없이 UPDATE 쿼리를 실행하면 InvalidDataAccessApiUsageException 발생.
    // WHY clearAutomatically = true: 벌크 연산은 영속성 컨텍스트를 우회하므로,
    // DB는 변경되지만 1차 캐시의 Entity는 옛날 값 그대로. clear로 캐시를 비워야 다음 조회 시 최신값 반환.
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Post p SET p.viewCount = 0")
    int resetAllViewCounts();

    // WHY DTO Projection (JPQL 생성자 방식):
    // Entity 전체(Post의 모든 필드 + LAZY 프록시)를 로드하는 대신,
    // 필요한 3개 필드만 SELECT → DB에서 전송하는 데이터량 감소 + 영속성 컨텍스트에 올리지 않음.
    // new 키워드 뒤에 DTO의 전체 패키지 경로(FQCN)가 필요.
    @Query("SELECT new com.example.board.dto.PostListDto(p.id, p.title, p.user.username) " +
           "FROM Post p JOIN p.user")
    List<PostListDto> findAllAsDto();
}
