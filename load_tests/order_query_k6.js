// javascript
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { SharedArray } from 'k6/data';

// 配置：單腳本透過 env MODE=cached|uncached 切換行為
export let options = {
  scenarios: {
    orders: {
      executor: 'constant-arrival-rate',
      rate: __ENV.RPS ? Number(__ENV.RPS) : 50, // 每秒請求數，預設 50
      timeUnit: '1s',
      duration: __ENV.DURATION || '1m',
      preAllocatedVUs: 50,
      maxVUs: 200,
    },
  },
  thresholds: {
    'http_req_failed': ['rate<0.01'],
    'checks': ['rate>0.98'],
    'http_req_duration': ['p(95)<500'],
  },
};

// 讀取測試用的 order id 清單（若沒有則使用提供的五個 id）
const orderIds = new SharedArray('orderIds', function () {
  try {
    // 使用相對路徑 `load_tests/order_ids.json`（可自行放真實 id 陣列）
    return JSON.parse(open('load_tests/order_ids.json'));
  } catch (e) {
    return [
      "d9fda0f9-4e30-4446-a0d5-0e966efa49b5",
      "064615fb-062d-4a3d-b879-de366cd375cc",
      "ac5c6dd2-9e70-44c9-80e6-66161cab42a4",
      "7ca7b4bf-d70e-47e5-a9ab-d0cea21b155e",
      "6cd5f927-6281-4d58-ada0-3ab8fb201b62"
    ];
  }
});

// 指定第一個 id 當作 "cached" 的目標 id
const cachedId = orderIds[0];

const latency = new Trend('order_query_latency_ms');
const success = new Counter('order_query_success_count');

// setup(): 取得 JWT 並在 cached 模式下做一次 warm-up（讓伺服器/Redis 建立快取）
export function setup() {
  const base = __ENV.BASE_URL || 'http://localhost:8081';
  const user = __ENV.TEST_USER || 'testuser@example.com';
  const pass = __ENV.TEST_PASS || 'testpass';
  const maxRetries = Number(__ENV.LOGIN_RETRIES) || 3;
  const retryDelayMs = Number(__ENV.LOGIN_RETRY_DELAY_MS) || 500;

  let token = '';
  let lastRes = null;

  for (let attempt = 1; attempt <= maxRetries; attempt++) {
    const loginRes = http.post(
      `${base}/api/auth/login`,
      JSON.stringify({ email: user, password: pass }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    lastRes = loginRes;

    // 嘗試從常見字段讀取 token
    let parsed = null;
    try {
      parsed = loginRes.json();
    } catch (e) {
      parsed = null;
    }

    token = (parsed && (
      parsed.token || parsed.accessToken || parsed.access_token || parsed.jwt || parsed.access_Token ||
      (parsed.data && (parsed.data.token || parsed.data.accessToken || parsed.data.access_token))
    )) || '';

    if (token) {
      console.log(`Login success on attempt ${attempt}`);
      break;
    }

    // 如果 HTTP 狀態不是 200/201，也要繼續重試
    if (attempt < maxRetries) {
      console.log(`Login attempt ${attempt} failed (status=${loginRes.status}), retrying in ${retryDelayMs}ms...`);
      sleep(retryDelayMs / 1000);
    }
  }

  if (!token) {
    // 在 k6 的 setup 裡丟錯會中止整支測試，這樣可以避免無意義的未授權壓力測試
    const bodyPreview = lastRes ? lastRes.body : 'no-response';
    throw new Error(`Failed to obtain JWT after ${maxRetries} attempts. Last response status=${lastRes ? lastRes.status : 'none'}, body=${bodyPreview}`);
  }

  // 若是 cached 模式，對 cachedId 做一次 GET 以觸發快取
  if ((__ENV.MODE || 'cached') === 'cached') {
    const warm = http.get(`${base}/api/orders/${cachedId}`, { headers: { Authorization: `Bearer ${token}` } });
    console.log(`Warm cache GET /api/orders/${cachedId} -> ${warm.status}`);
  } else {
    console.log('Uncached mode: no warm-up performed');
  }

  return { token };
}

// 每個 VU 都執行 default，依照 MODE 選擇使用同一 id（cached）或隨機 id（uncached）
export default function (data) {
  const base = __ENV.BASE_URL || 'http://localhost:8081';
  const token = data.token;
  const mode = (__ENV.MODE || 'cached');

  let id;
  if (mode === 'cached') {
    id = cachedId; // 重複同一 id，命中快取
  } else {
    // uncached: 隨機挑一個不同於 cachedId 的 id，盡量造成快取失敗
    id = orderIds[Math.floor(Math.random() * orderIds.length)];
    if (id === cachedId) {
      id = orderIds[(Math.floor(Math.random() * (orderIds.length - 1)) + 1) % orderIds.length];
    }
  }

  const res = http.get(`${base}/api/orders/${id}`, { headers: { Authorization: `Bearer ${token}` } });

  const ok = check(res, {
    'status is 200': (r) => r.status === 200,
  });

  latency.add(res.timings.duration);
  if (ok) success.add(1);
}

export function teardown(data) {
  console.log('Test finished');
}
