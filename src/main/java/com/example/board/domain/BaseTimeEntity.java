package com.example.board.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

// WHY @MappedSuperclass: 이 클래스는 테이블을 생성하지 않고, 자식 Entity에 필드만 상속.
// @Inheritance와 차이: @Inheritance는 실제 테이블 전략(JOINED, SINGLE_TABLE)을 만들지만,
// @MappedSuperclass는 순수 필드 상속만 제공.
// WHY @EntityListeners: JPA 엔티티 생명주기 이벤트(PrePersist, PreUpdate)에
// AuditingEntityListener가 자동으로 createdAt/updatedAt 값�� 채워줌.
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class BaseTimeEntity {

    // WHY @CreatedDate: Entity가 최초 persist될 때 현재 시간 자동 설정.
    // updatable = false: 이후 수정 시에도 createdAt은 변경 안 됨.
    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // WHY @LastModifiedDate: Entity가 수정(flush)될 때마다 ��재 시간으로 자동 갱신.
    @LastModifiedDate
    private LocalDateTime updatedAt;
}
