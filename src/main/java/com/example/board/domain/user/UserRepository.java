package com.example.board.domain.user;

import org.springframework.data.jpa.repository.JpaRepository;

// WHY JpaRepository<User, Long>: Spring Data JPA가 런타임에 프록시 구현체를 자동 생성.
// save, findById, findAll, delete 등 기본 CRUD 메서드가 자동 제공된다.
// 인터페이스만 정의하면 되고, 구현체를 직접 작성할 필요 없음.
public interface UserRepository extends JpaRepository<User, Long> {
}
