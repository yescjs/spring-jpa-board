package com.example.board.init;

import com.example.board.domain.comment.Comment;
import com.example.board.domain.comment.CommentRepository;
import com.example.board.domain.post.Post;
import com.example.board.domain.post.PostRepository;
import com.example.board.domain.user.User;
import com.example.board.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.IntStream;

// WHY @Component + CommandLineRunner: Spring Boot 앱 기동 직후 run() 메서드가 자동 실행됨.
// WHY @Profile("!test"): 테스트 환경("test" profile)에서는 실행되지 않음 → 테스트 데이터 오염 방지.
// WHY @Slf4j: 초기화 진행 상황을 로그로 남기기 위함.
@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;

    // WHY @Transactional: 여러 엔티티를 영속성 컨텍스트에 올려 배치 처리.
    // 트랜잭션이 없으면 각 save() 호출마다 별도 커밋 → 성능 저하.
    @Override
    @Transactional
    public void run(String... args) {
        // WHY: create-drop 모드라 재시작 때마다 DB가 리셋되지만, 혹시 모를 중복 방지.
        if (userRepository.count() > 0) {
            log.info("테스트 데이터가 이미 존재합니다. 초기화 스킵.");
            return;
        }

        log.info("=== 테스트 데이터 초기화 시작 ===");

        // 1) 유저 50명 생성
        // WHY IntStream.rangeClosed(1, 50): user1 ~ user50
        List<User> users = IntStream.rangeClosed(1, 50)
                .mapToObj(i -> userRepository.save(
                        new User("user" + i, "user" + i + "@test.com")))
                .toList();

        // 2) 각 유저마다 게시글 1개 + 댓글 1개 생성 (총 50개 게시글, 50개 댓글)
        users.forEach(user -> {
            Post post = postRepository.save(
                    new Post("제목 by " + user.getUsername(),
                            "내용입니다. 본문 by " + user.getUsername(),
                            user));
            commentRepository.save(
                    new Comment("댓글입니다. by " + user.getUsername(), post, user));
        });

        log.info("=== 테스트 데이터 초기화 완료: 유저 {}명, 게시글 {}개, 댓글 {}개 ===",
                userRepository.count(), postRepository.count(), commentRepository.count());
    }
}
