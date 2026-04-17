package com.example.board.dto;

import lombok.Getter;
import lombok.Setter;

// WHY: 검색 조건을 담는 DTO. null이면 해당 조건 무시 → 동적 쿼리.
// @Setter: Spring MVC가 쿼리 파라미터를 바인딩하려면 setter 필요.
@Getter
@Setter
public class PostSearchCondition {
    private String title;       // 제목 포함 검색 (LIKE)
    private String authorName;  // 작성자명 일치 검색 (EQ)
}
