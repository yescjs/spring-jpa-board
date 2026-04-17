package com.example.board.domain.post;

import com.example.board.domain.user.User;
import com.example.board.dto.PostDetailDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

// WHY @ExtendWith(MockitoExtension.class): Spring 컨텍스트 없이 순수 Mockito만으로 테스트.
// @DataJpaTest 대비 장점: DB 필요 없음, 밀리초 단위 실행, Service 비즈니스 로직만 격리 검증.
// WHY @Mock + @InjectMocks: @Mock이 가짜 Repository를 만들고,
// @InjectMocks가 PostService의 생성자에 Mock을 자동 주입.
// 이로써 "DB 없이 Service 로직만 테스트"가 가능.
@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    PostRepository postRepository;

    @InjectMocks
    PostService postService;

    @Test
    @DisplayName("존재하는 게시글 조회 시 PostDetailDto 반환")
    void 존재하는_게시글_조회_성공() {
        // given
        // WHY: User의 id는 리플렉션으로 설정할 수 없으므로, 생성자로 만든 후
        // Mockito가 findById 호출 시 이 객체를 반환하도록 설정.
        User user = new User("tester", "test@example.com");
        Post post = new Post("테스트 제목", "테스트 내용", user);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        // when
        // WHY: @Cacheable은 AOP 프록시 기반이므로 Mockito 단위 테스트에서는 동작하지 않음.
        // 여기서는 순수 Service 로직(findById + PostDetailDto 변환)만 검증.
        PostDetailDto result = postService.getPost(1L);

        // then
        assertThat(result.getTitle()).isEqualTo("테스트 제목");
        assertThat(result.getAuthorName()).isEqualTo("tester");
    }

    @Test
    @DisplayName("존재하지 않는 게시글 조회 시 예외 발생")
    void 존재하지_않는_게시글_조회시_예외_발생() {
        // given
        when(postRepository.findById(999L)).thenReturn(Optional.empty());

        // when / then
        // WHY: Service에서 orElseThrow로 예외를 던지는 것을 검증.
        // Repository는 Optional.empty()를 반환하고, "예외 판단"은 Service의 책임.
        assertThatThrownBy(() -> postService.getPost(999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("게시글을 찾을 수 없습니다");
    }
}
