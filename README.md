# Spring Boot + JPA + Redis 게시판 API

JPA 심화 학습 + Redis 캐싱 성능 최적화 프로젝트. N+1 문제 해결부터 영속성 컨텍스트, Querydsl, 낙관적 락까지 JPA 핵심 개념을 실습 코드와 테스트로 검증했습니다.

---

## 핵심 성과

| 최적화 | Before | After | 개선율 |
|--------|--------|-------|-------|
| JPA N+1 (쿼리 수) | 51회 | 1회 | **98% 감소** |
| Redis 캐싱 (평균 응답시간) | 61.8ms | 13.08ms | **78.8% 단축** |
| Redis 캐싱 (P95 응답시간) | 83.85ms | 25.41ms | **69.7% 단축** |
| 처리량 | 4.7 req/s | 427 req/s | **90.8배** |

---

## 기술 스택

| 영역 | 기술 |
|------|------|
| 언어/프레임워크 | Java 17, Spring Boot 3.5 |
| ORM | Spring Data JPA + Hibernate |
| 동적 쿼리 | Querydsl 5.1 (BooleanExpression 패턴) |
| DB | MySQL 8 (Docker), H2 (테스트) |
| 캐시 | Redis 7 (Spring Cache @Cacheable) |
| 테스트 | JUnit 5, @DataJpaTest, Mockito |
| 성능 측정 | k6 |
| 컨테이너 | Docker Compose |

---

## 아키텍처

```
HTTP 요청
    ↓
[Controller]  — 요청 파싱, 응답 직렬화
    ↓
[Service]     — 비즈니스 로직 + @Cacheable + @Transactional
    ↓
[Repository]  — JpaRepository + Querydsl (PostRepositoryCustom)
    ↓
[Entity]      — @Entity, 연관관계 매핑, @Version, BaseTimeEntity
    ↓
[MySQL / Redis]
```

---

## JPA 핵심 개념 실습

### N+1 문제 해결

```
Before: postRepository.findAll()
  → SELECT * FROM posts          (1번)
  → SELECT * FROM users WHERE id=?  (×50번)
  = 총 51회

After: postRepository.findAllWithUser()
  → SELECT p.*, u.* FROM posts p JOIN users u ON u.id = p.user_id
  = 총 1회 (98% 감소)
```

### Redis Cache-Aside 패턴

```
GET /api/posts/1
  → Redis 확인 → MISS → DB 조회 → Redis 저장 (TTL 10분)
  → Redis 확인 → HIT → DB 쿼리 0회 → 즉시 응답
```

### 영속성 컨텍스트 + Dirty Checking

```java
// save() 호출 없이 필드 변경만으로 UPDATE 자동 발생
@Transactional
public void updateUsername(Long id, String name) {
    User user = userRepository.findById(id).orElseThrow();
    user.updateUsername(name);  // flush 시점에 UPDATE 쿼리 자동 생성
}
```

### 낙관적 락 (@Version)

```java
// 동시 수정 시 OptimisticLockException으로 충돌 감지
@Version
private Long version;
// UPDATE posts SET title=?, version=1 WHERE id=? AND version=0
```

### Querydsl 동적 검색

```java
// BooleanExpression이 null이면 조건 자동 무시 → 동적 쿼리
.where(titleContains(title), authorNameEq(authorName))

private BooleanExpression titleContains(String title) {
    return title != null ? post.title.containsIgnoreCase(title) : null;
}
```

### 벌크 연산 + DTO Projection

```java
// 벌크: 영속성 컨텍스트 우회 → clearAutomatically 필수
@Modifying(clearAutomatically = true)
@Query("UPDATE Post p SET p.viewCount = 0")
int resetAllViewCounts();

// DTO Projection: 필요한 컬럼만 SELECT → 성능↑
@Query("SELECT new com.example.board.dto.PostListDto(p.id, p.title, p.user.username) FROM Post p JOIN p.user")
List<PostListDto> findAllAsDto();
```

---

## 실행 방법

### 1. Docker Compose (MySQL + Redis)

```bash
docker-compose up -d
```

### 2. 앱 실행 (Java 17 필요)

```bash
# Linux/Mac
export JAVA_HOME=/path/to/jdk-17
./gradlew bootRun

# Windows PowerShell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew bootRun
```

서버 주소: `http://localhost:8080`

---

## API 엔드포인트

| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/posts` | 게시글 목록 (fetch join) |
| GET | `/api/posts/{id}` | 게시글 상세 (Redis 캐시) |
| GET | `/api/posts/search?title=&authorName=` | 동적 검색 (Querydsl) |
| DELETE | `/api/posts/{id}` | 게시글 삭제 (캐시 무효화) |

---

## 테스트 (23개)

```bash
./gradlew test
```

| 테스트 클래스 | 테스트 수 | 검증 내용 |
|-------------|---------|---------|
| PostRepositoryTest | 4개 | CRUD, fetch join |
| PostServiceTest | 2개 | Mockito 단위 테스트 |
| PersistenceContextTest | 3개 | Dirty Checking, 1차 캐시, 준영속 |
| PostCascadeTest | 3개 | Cascade, orphanRemoval |
| JpaAuditingTest | 2개 | @CreatedDate, @LastModifiedDate |
| PostConcurrencyTest | 2개 | @Version 낙관적 락 |
| PostRepositoryCustomTest | 4개 | Querydsl 동적 검색 |
| PostBulkAndProjectionTest | 2개 | 벌크 연산, DTO Projection |
| BoardApplicationTests | 1개 | 컨텍스트 로딩 |
| **합계** | **23개** | |

---

## 성능 벤치마크 (k6)

```bash
# 캐시 없음 (Redis FLUSHALL 후)
k6 run k6/no-cache.js

# 캐시 활성화 (워밍업 후)
k6 run k6/with-cache.js
```

> 상세 결과: `성능_측정_결과.md`

---

## Entity 관계도

```
User (1) ──< Post (N) ──< Comment (N)
                │
                └─ @Version (낙관적 락)
                └─ BaseTimeEntity (createdAt, updatedAt)
```

| Entity | 핵심 매핑 |
|--------|---------|
| BaseTimeEntity | @MappedSuperclass, @CreatedDate, @LastModifiedDate |
| User | @Id, username, email, updateUsername() |
| Post | @ManyToOne User (LAZY), @OneToMany Comment (cascade ALL, orphanRemoval), @Version |
| Comment | @ManyToOne Post + @ManyToOne User |
