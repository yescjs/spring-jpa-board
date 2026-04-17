package com.example.board.domain.post;

import com.example.board.dto.PostSearchCondition;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static com.example.board.domain.post.QPost.post;
import static com.example.board.domain.user.QUser.user;

// WHY: PostRepositoryCustom의 구현체. 클래스명은 반드시 PostRepositoryImpl이어야 함.
// Spring Data JPA가 PostRepository + PostRepositoryCustom을 자동으로 연결.
@RequiredArgsConstructor
public class PostRepositoryImpl implements PostRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<Post> search(PostSearchCondition condition) {
        // WHY: Querydsl로 타입 안전한 동적 쿼리 작성.
        // JPQL 문자열과 달리 컴파일 타임에 필드명 오타를 감지할 수 있음.
        // BooleanExpression이 null이면 where 조건에서 자동 무시 → 동적 쿼리 자연스럽게 구현.
        return queryFactory
                .selectFrom(post)
                .join(post.user, user).fetchJoin()  // N+1 방지
                .where(
                        titleContains(condition.getTitle()),
                        authorNameEq(condition.getAuthorName())
                )
                .orderBy(post.id.desc())
                .fetch();
    }

    // WHY BooleanExpression 반환: null을 반환하면 Querydsl의 where()에서 해당 조건을 무시.
    // BooleanBuilder와 달리 각 조건을 독립 메서드로 분리하여 가독성↑, 재사용↑.
    // 이 패턴이 Querydsl 동적 쿼리의 핵심 — BooleanBuilder보다 권장됨.
    private BooleanExpression titleContains(String title) {
        return title != null ? post.title.containsIgnoreCase(title) : null;
    }

    private BooleanExpression authorNameEq(String authorName) {
        return authorName != null ? user.username.eq(authorName) : null;
    }
}
