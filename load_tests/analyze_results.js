// analyze_results.js
import fs from 'fs';

// ===== 工具函式 =====
function percentile(arr, p) {
  if (arr.length === 0) return 0;
  const sorted = [...arr].sort((a, b) => a - b);
  const idx = Math.floor((p / 100) * (sorted.length - 1));
  return sorted[idx];
}

function format(ms) {
  return ms.toFixed(2).padStart(7, ' ');
}

// ===== 主程式 =====
const FILE = './load_tests/result_all.json';

if (!fs.existsSync(FILE)) {
  console.error(`❌ 找不到檔案: ${FILE}`);
  process.exit(1);
}

const raw = fs.readFileSync(FILE, 'utf8')
  .split('\n')
  .filter(line => line.trim() !== '')
  .map(line => {
    try {
      return JSON.parse(line);
    } catch {
      return null;
    }
  })
  .filter(Boolean);

// 取出 latency_ms metric
const points = raw.filter(e => e.metric === 'latency_ms' && e.data?.tags?.mode);

const groups = {};
for (const p of points) {
  const mode = p.data.tags.mode || 'unknown';
  const val = p.data.value;
  if (!groups[mode]) groups[mode] = [];
  groups[mode].push(val);
}

// ===== 計算統計 =====
const results = Object.entries(groups).map(([mode, arr]) => {
  const avg = arr.reduce((a, b) => a + b, 0) / arr.length;
  const p95 = percentile(arr, 95);
  const max = Math.max(...arr);
  return { mode, avg, p95, max, count: arr.length };
});

// ===== 輸出表格 =====
console.log('\n📊 Redis Cache 壓測結果 Summary');
console.log('╔══════════╦══════════╦══════════╦══════════╦══════════╗');
console.log('║   Mode   ║ Avg(ms)  ║ P95(ms)  ║ Max(ms)  ║ Count    ║');
console.log('╠══════════╬══════════╬══════════╬══════════╬══════════╣');
for (const r of results) {
  console.log(
    `║ ${r.mode.padEnd(8)} ║ ${format(r.avg)} ║ ${format(r.p95)} ║ ${format(r.max)} ║ ${r.count
      .toString()
      .padStart(7, ' ')} ║`
  );
}
console.log('╚══════════╩══════════╩══════════╩══════════╩══════════╝\n');
