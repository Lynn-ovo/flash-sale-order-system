// 用法：
//   1. 先调用一次预热接口，给商品1号塞入100件库存：
//      curl -X POST http://localhost:8080/api/seckill/warmup/1
//      (记得先手动往Postgres插一条 id=1, stock=100 的商品)
//   2. 安装k6: https://k6.io/docs/get-started/installation/
//   3. 运行: k6 run loadtest/seckill_load_test.js
//
// 这个脚本模拟200个虚拟用户在10秒内并发抢购同一件商品（库存100件），
// 用来验证：最终卖出的商品数量是否精确等于100（不超卖、不少卖），
// 并记录P95/P99延迟——这两组数据就是简历里可以写的量化指标。

import http from 'k6/http';
import { check } from 'k6';

export const options = {
    vus: 200,          // 200个并发虚拟用户
    duration: '10s',
    thresholds: {
        http_req_duration: ['p(95)<500'], // P95延迟目标：500ms内
    },
};

const PRODUCT_ID = 1;

export default function () {
    const userId = Math.floor(Math.random() * 100000);
    const payload = JSON.stringify({ userId, productId: PRODUCT_ID });
    const params = { headers: { 'Content-Type': 'application/json' } };

    const res = http.post(
        `http://localhost:8080/api/seckill/${PRODUCT_ID}`,
        payload,
        params
    );

    check(res, {
        '返回200': (r) => r.status === 200,
    });
}

// 压测结束后，去检查数据库里 orders 表按 product_id=1 count(*) 的结果，
// 应该恰好等于预热时设置的库存数（比如100），一件都不多，一件都不少。
// 这个"count(*) == 预设库存"的验证结果，就是你简历里
// "validated zero overselling under 200 concurrent virtual users" 的数据来源。
