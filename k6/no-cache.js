import http from 'k6/http';
import { check, sleep } from 'k6';

// WHY: Redis 캐시가 없는 상태에서의 DB 직접 조회 성능 측정
// 실행 전: docker exec board-redis redis-cli FLUSHALL
export const options = {
    vus: 5,
    duration: '30s',
};

export default function () {
    // 매 요청마다 다른 게시글 ID를 조회 → 캐시 MISS 유도
    const id = Math.floor(Math.random() * 50) + 1;
    const res = http.get(`http://localhost:8080/api/posts/${id}`);

    check(res, {
        'status is 200': (r) => r.status === 200,
    });

    sleep(1);
}
