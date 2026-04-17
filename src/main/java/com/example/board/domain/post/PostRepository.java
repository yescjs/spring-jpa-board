package com.example.board.domain.post;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
