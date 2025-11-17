import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { SharedArray } from 'k6/data';

// === 共用設定 ===
const productIds = new SharedArray('productIds', function () {
  try {
    return JSON.parse(open('load_tests/product_ids.json'));
  } catch (e) {
    console.error('⚠️ 無法載入 product_ids.json');
    return [];
  }
});

const base = __ENV.BASE_URL || 'http://localhost:8081';
const RPS = Number(__ENV.RPS || 10);
const DURATION = __ENV.DURATION || '30s';
const WARMUP = Number(__ENV.WARMUP || 3);

// === 指標 ===
const latency = new Trend('latency_ms', true);
const respSize = new Trend('response_size_bytes', true);
const success = new Counter('success_count');

const cachedId = productIds.length > 0 ? productIds[0] : null;
const modes = ['cached', 'uncached', 'mixed'];

// === 模式測試函式 ===
function runMode(mode) {
  console.log(`\n🚀 Running mode: ${mode.toUpperCase()}`);

  // warm-up for cached
  if (mode === 'cached' && cachedId) {
    console.log(`🧊 Warm-up ${WARMUP} 次 (${cachedId})`);
    for (let i = 0; i < WARMUP; i++) {
      const warm = http.get(`${base}/api/v1/products/${cachedId}`);
      console.log(`Warmup ${i + 1}/${WARMUP} -> ${warm.status}`);
      sleep(0.05);
    }
  }

  const start = Date.now();
  const endTime = start + parseDuration(DURATION);
  let count = 0;

  while (Date.now() < endTime) {
    let id;

    if (mode === 'cached' && cachedId) {
      id = cachedId;
    } else if (mode === 'mixed' && productIds.length > 0) {
      id = Math.random() < 0.5 ? cachedId : randomId();
    } else {
      id = randomId();
    }

    const url = id ? `${base}/api/v1/products/${id}` : `${base}/api/v1/products`;
    const res = http.get(url);

    const ok = check(res, { 'status is 200': (r) => r.status === 200 });
    latency.add(res.timings.duration, { mode });
    respSize.add(res.body ? res.body.length : 0, { mode });
    if (ok) success.add(1);

    count++;
    sleep(1 / RPS); // pacing
  }

  const totalTime = (Date.now() - start) / 1000;
  console.log(`✅ Mode [${mode}] finished: ${count} requests in ${totalTime}s`);
}

// === 工具函式 ===
function randomId() {
  if (productIds.length === 0) return '';
  return productIds[Math.floor(Math.random() * productIds.length)];
}

function parseDuration(str) {
  const match = str.match(/(\d+)([smh])/);
  if (!match) return 30000; // default 30s
  const value = parseInt(match[1]);
  const unit = match[2];
  if (unit === 's') return value * 1000;
  if (unit === 'm') return value * 60 * 1000;
  if (unit === 'h') return value * 60 * 60 * 1000;
  return value * 1000;
}

// === k6 entry ===
export function setup() {
  console.log('🧠 Starting all modes test: cached, uncached, mixed');
  return {};
}

export default function () {
  // 只執行一次
  if (__ITER === 0) {
    for (const mode of modes) {
      runMode(mode);
    }
  }
  // 停止後續執行
  if (__ITER > 0) {
    console.log('All modes executed, exiting.');
  }
}

export function teardown() {
  console.log('🏁 All tests finished');
}
