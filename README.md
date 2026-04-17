# Spring Boot + JPA + Redis 게시판 API

JPA N+1 문제 해결과 Redis 캐싱 성능 최적화 실습 프로젝트.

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
[Service]     — 비즈니스 로직 + @Cacheable
    ↓
[Repository]  — Spring Data JPA (JpaRepository)
    ↓
[Entity]      — @Entity, 연관관계 매핑
    ↓
[MySQL / Redis]
```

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
  → Redis 확인 → MISS → DB 조회 → Redis 저장 → 응답
  → Redis 확인 → HIT → DB 쿼리 0회 → 즉시 응답
```

---

## 실행 방법

### 1. Docker Compose (MySQL + Redis)

```bash
cd board-api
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
| DELETE | `/api/posts/{id}` | 게시글 삭제 (캐시 무효화) |

---

## 테스트

```bash
./gradlew test
```

| 테스트 클래스 | 테스트 수 | 방식 |
|-------------|---------|------|
| PostRepositoryTest | 4개 | @DataJpaTest + H2 |
| PostServiceTest | 2개 | Mockito 단위 테스트 |
| **합계** | **6개** | |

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
```

| Entity | 핵심 매핑 |
|--------|---------|
| User | @Id, username, email |
| Post | @ManyToOne User (LAZY, 연관관계 주인), @OneToMany Comment |
| Comment | @ManyToOne Post + @ManyToOne User |
