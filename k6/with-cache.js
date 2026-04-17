import http from 'k6/http';
import { check, sleep } from 'k6';

// WHY: Redis 캐시 워밍업 후 캐시 HIT 상태에서의 성능 측정
export const options = {
    vus: 50,
    duration: '30s',
};

// 캐시 워밍업: 모든 게시글을 한 번씩 조회하여 Redis에 저장
export function setup() {
    for (let i = 1; i <= 50; i++) {
        http.get(`http://localhost:8080/api/posts/${i}`);
    }
    console.log('Cache warmup complete: 50 posts cached');
}

export default function () {
    const id = Math.floor(Math.random() * 50) + 1;
    const res = http.get(`http://localhost:8080/api/posts/${id}`);

    check(res, {
        'status is 200': (r) => r.status === 200,
    });

    sleep(0.1);
}
