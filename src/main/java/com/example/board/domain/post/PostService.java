package com.example.board.domain.post;

import com.example.board.dto.PostListDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;

    // WHY @Transactional(readOnly = true): 읽기 전용 트랜잭션 → Dirty Checking 비활성화 → 성능 이점.
    // 또한 LAZY 로딩이 트랜잭션 안에서만 동작하므로 @Transactional 필수.
    // (트랜잭션 없으면 LazyInitializationException 발생)
    //
    // ⚠️ N+1 발생 버전:
    // postRepository.findAll() → SELECT * FROM posts (쿼리 1번)
    // .map(PostListDto::from) → post.getUser() 호출 × 50회 → SELECT * FROM users WHERE id=? (쿼리 50번)
    // 총 51번의 쿼리가 실행됨 → Task 5에서 fetch join으로 해결 예정
    @Transactional(readOnly = true)
    public List<PostListDto> getPostList() {
        return postRepository.findAll()
                .stream()
                .map(PostListDto::from)
                .toList();
    }
}
