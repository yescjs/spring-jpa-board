package com.example.board.domain.post;

import com.example.board.dto.PostDetailDto;
import com.example.board.dto.PostListDto;
import com.example.board.dto.PostSearchCondition;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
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

    // WHY @Cacheable(value = "post", key = "#id"):
    // - value = "post": Redis에 "post" 네임스페이스로 캐시 저장
    // - key = "#id": 메서드 파라미터 id를 캐시 키로 사용 → Redis 키: "post::1"
    // - 첫 호출: DB 조회 → 결과를 Redis에 JSON 직렬화하여 저장 → 반환
    // - 이후 호출: DB 조회 없이 Redis에서 역직렬화하여 즉시 반환 (Cache-Aside 패턴)
    // - AOP 프록시가 메서드 호출 전에 캐시를 확인하므로, 메서드 내부 코드는 캐시 HIT 시 실행 안 됨
    @Cacheable(value = "post", key = "#id")
    @Transactional(readOnly = true)
    public PostDetailDto getPost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다. id=" + id));
        return PostDetailDto.from(post);
    }

    // WHY @CacheEvict: 게시글 삭제 시 해당 캐시도 무효화 → 삭제된 글이 캐시에서 반환되는 것 방지.
    // 캐시 무효화 없이 삭제만 하면, TTL(10분) 동안 삭제된 게시글이 캐시에서 조회되는 불일치 발생.
    @Transactional(readOnly = true)
    public List<PostListDto> search(PostSearchCondition condition) {
        return postRepository.search(condition)
                .stream()
                .map(PostListDto::from)
                .toList();
    }

    @CacheEvict(value = "post", key = "#id")
    @Transactional
    public void deletePost(Long id) {
        postRepository.deleteById(id);
    }
}
