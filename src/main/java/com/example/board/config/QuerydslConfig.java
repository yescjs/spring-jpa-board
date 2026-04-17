package com.example.board.config;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// WHY: JPAQueryFactory를 빈으로 등록하여 Repository에서 주입받아 사용.
// EntityManager를 생성자에 전달하면 Querydsl이 JPA를 통해 쿼리를 실행.
@Configuration
public class QuerydslConfig {

    @Bean
    public JPAQueryFactory jpaQueryFactory(EntityManager entityManager) {
        return new JPAQueryFactory(entityManager);
    }
}
