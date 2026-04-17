package com.example.board.domain.post;

import com.example.board.dto.PostDetailDto;
import com.example.board.dto.PostListDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping
    public ResponseEntity<List<PostListDto>> getPostList() {
        return ResponseEntity.ok(postService.getPostList());
    }

    // WHY: 첫 호출 시 DB 조회 + Redis 캐시 저장, 이후 호출 시 Redis에서 바로 반환.
    // 콘솔 로그에서 첫 요청은 Hibernate SQL 출력, 두 번째 요청은 SQL 없음으로 확인.
    @GetMapping("/{id}")
    public ResponseEntity<PostDetailDto> getPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPost(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ResponseEntity.noContent().build();
    }
}
