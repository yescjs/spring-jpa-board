package com.example.board.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// WHY: @EnableJpaAuditing 없이 @CreatedDate/@LastModifiedDate를 써도 값이 채워지지 않음.
// 이 설정이 AuditingEntityListener를 활성화하여 엔티티 이벤트 시 자동 값 주입.
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
