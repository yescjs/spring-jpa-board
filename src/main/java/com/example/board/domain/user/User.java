package com.example.board.domain.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// WHY @Entity: 이 클래스가 JPA가 관리하는 엔티티임을 선언. JPA가 리플렉션으로 이 클래스의 인스턴스를 생성하므로 @NoArgsConstructor(기본 생성자)가 필수다.
// WHY @Table(name = "users"): 기본 테이블명은 클래스명과 동일하지만, "user"는 MySQL 예약어이므로 "users"로 명시.
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class User {

    // WHY IDENTITY 전략: MySQL의 AUTO_INCREMENT에 PK 생성을 위임.
    // SEQUENCE 전략은 Oracle, TABLE 전략은 DB 의존성 최소화(성능 저하), AUTO는 DB에 따라 자동 선택.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;
    private String email;

    public User(String username, String email) {
        this.username = username;
        this.email = email;
    }

    // WHY: Dirty Checking 테스트를 위한 메서드.
    // setter 대신 의미 있는 이름의 메서드로 상태 변경 → DDD에서 권장하는 패턴.
    // 이 메서드 호출만으로 flush 시점에 UPDATE 쿼리가 자동 발생 (save() 불필요).
    public void updateUsername(String username) {
        this.username = username;
    }
}
