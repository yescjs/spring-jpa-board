package com.example.board.domain.post;

import com.example.board.dto.PostSearchCondition;

import java.util.List;

// WHY: Spring Data JPA의 Custom Repository 패턴.
// PostRepository가 이 인터페이스를 상속하면, PostRepositoryImpl의 구현이 자동 연결됨.
// 네이밍 규칙: {Repository이름}Custom → {Repository이름}Impl
public interface PostRepositoryCustom {
    List<Post> search(PostSearchCondition condition);
}
