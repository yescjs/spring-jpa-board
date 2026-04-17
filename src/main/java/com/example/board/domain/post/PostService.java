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
    //
    // ✅ N+1 해결 버전:
    // findAllWithUser() → SELECT p FROM Post p JOIN FETCH p.user (쿼리 1번)
    // User가 이미 채워져 있으므로 PostListDto.from()에서 추가 쿼리 0번
    // Before: 51번 → After: 1번 (98% 감소)
    @Transactional(readOnly = true)
    public List<PostListDto> getPostList() {
        return postRepository.findAllWithUser()
                .stream()
                .map(PostListDto::from)
                .toList();
    }
}
