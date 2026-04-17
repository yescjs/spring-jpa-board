package com.example.board.domain.post;

import com.example.board.domain.BaseTimeEntity;
import com.example.board.domain.comment.Comment;
import com.example.board.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

// WHY extends BaseTimeEntity: createdAt, updatedAt 필드를 상속받아 자동 관리.
// Post에 직접 선언하던 createdAt 필드를 제거하고, Auditing으로 대체.
@Entity
@Table(name = "posts")
@Getter
@NoArgsConstructor
public class Post extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    // WHY TEXT: VARCHAR의 기본 길이(255)보다 긴 본문을 저장하기 위해 columnDefinition으로 TEXT 타입 지정.
    @Column(columnDefinition = "TEXT")
    private String content;

    private int viewCount;

    // WHY @Version: 낙관적 락(Optimistic Lock) 필드.
    // UPDATE 시 JPA가 자동으로 WHERE version = ? AND id = ? 조건을 추가.
    // 다른 트랜잭션이 먼저 수정하여 version이 올라갔으면 → 조건 불일치 → OptimisticLockException.
    // DB 락 없이 애플리케이션 레벨에서 동시 수정 충돌을 감지하는 방식.
    @Version
    private Long version;

    // WHY @ManyToOne + FetchType.LAZY: 게시글 N개가 유저 1명에 속하므로 @ManyToOne.
    // LAZY로 지정하면 Post 조회 시 User는 조회하지 않고 프록시 객체만 생성.
    // 실제 user 필드 접근 시점에 SELECT 쿼리가 추가로 발생 → 이것이 N+1 문제의 원인(의도된 설계).
    // EAGER로 하면 Post 조회 시마다 User를 강제 JOIN → 불필요한 데이터 로딩 + 쿼리 최적화 제어 불가.
    // WHY @JoinColumn(name = "user_id"): FK 컬럼명을 명시. 생략 시 "user_id"가 기본값으로 쓰이지만 명시하는 것이 가독성↑
    // 연관관계 주인 = FK를 가진 쪽 = 여기(Post) → Post가 User-Post 관계의 "주인"
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // WHY @OneToMany(mappedBy = "post"): Comment가 주인이므로 여기는 mappedBy로 읽기 전용 지정.
    // mappedBy = "post" → Comment 클래스의 "post" 필드가 FK를 소유한다고 JPA에 알림.
    // WHY cascade = CascadeType.ALL: Post 저장 시 Comment도 함께 저장/삭제됨 → 생명주기 연동.
    // WHY orphanRemoval는 Task 11에서 추가: 지금은 단순 Cascade만 적용.
    // WHY new ArrayList<>() 초기화: NullPointerException 방지 + JPA가 PersistentBag으로 교체하기 전 안전.
    // WHY orphanRemoval = true: 부모(Post)의 comments 컬렉션에서 제거된 Comment는
    // "고아 객체"가 되어 DB에서도 자동 DELETE됨.
    // CascadeType.ALL만으로는 "부모 삭제 시 자식 삭제"만 가능하고,
    // "컬렉션에서 제거 시 자식 삭제"는 orphanRemoval이 필요.
    @OneToMany(mappedBy = "post", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Comment> comments = new ArrayList<>();

    public Post(String title, String content, User user) {
        this.title = title;
        this.content = content;
        this.user = user;
        this.viewCount = 0;
    }

    public void updateTitle(String title) {
        this.title = title;
    }
}
