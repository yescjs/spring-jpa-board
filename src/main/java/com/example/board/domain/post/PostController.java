package com.example.board.domain.post;

import com.example.board.dto.PostListDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    // WHY: GET /api/posts → N+1 재현 지점.
    // 브라우저 또는 curl로 호출 후 콘솔의 Hibernate SQL 로그에서 쿼리 수를 세면 됨.
    @GetMapping
    public ResponseEntity<List<PostListDto>> getPostList() {
        return ResponseEntity.ok(postService.getPostList());
    }
}
