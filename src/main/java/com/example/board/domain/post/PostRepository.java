package com.example.board.domain.post;

import org.springframework.data.jpa.repository.JpaRepository;

// WHY: 현재는 기본 CRUD만 사용. Task 5에서 N+1 해결을 위한 findAllWithUser() 추가 예정.
public interface PostRepository extends JpaRepository<Post, Long> {
}
