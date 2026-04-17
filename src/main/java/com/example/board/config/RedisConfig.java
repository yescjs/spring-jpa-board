package com.example.board.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;

// WHY @EnableCaching: Spring AOP가 @Cacheable/@CacheEvict 어노테이션을 감지하여
// 메서드 호출을 프록시로 감싼다. 이 설정 없이는 캐시 어노테이션이 무시됨.
@Configuration
@EnableCaching
public class RedisConfig {

    // WHY 커스텀 CacheManager: 기본 설정 대신 TTL과 직렬화 방식을 명시적으로 지정.
    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                // WHY TTL 10분: 게시글 상세 데이터가 10분간 캐시됨.
                // 너무 짧으면 캐시 효과↓, 너무 길면 데이터 불일치 가능성↑
                .entryTtl(Duration.ofMinutes(10))
                // WHY 커스텀 ObjectMapper: GenericJackson2JsonRedisSerializer의 기본 ObjectMapper는
                // Java 8 날짜(LocalDateTime)를 처리하지 못함 → JavaTimeModule 등록 필수.
                // activateDefaultTyping: JSON에 클래스 타입 정보를 포함 → 역직렬화 시 올바른 타입 복원.
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(redisSerializer())
                );

        return RedisCacheManager.builder(factory)
                .cacheDefaults(config)
                .build();
    }

    private GenericJackson2JsonRedisSerializer redisSerializer() {
        ObjectMapper om = new ObjectMapper();
        // WHY JavaTimeModule: LocalDateTime, LocalDate 등 Java 8 날짜 타입 직렬화 지원
        om.registerModule(new JavaTimeModule());
        // WHY activateDefaultTyping: JSON에 "@class" 필드를 추가하여 역직렬화 시
        // 정확한 타입(PostDetailDto)으로 복원. 없으면 LinkedHashMap으로 반환됨.
        om.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfBaseType(Object.class)
                        .build(),
                ObjectMapper.DefaultTyping.NON_FINAL
        );
        return new GenericJackson2JsonRedisSerializer(om);
    }
}
