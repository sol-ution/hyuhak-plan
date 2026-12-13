// 저장소 전체 시험. 사용법: node scripts/test_all.mjs
// scripts/tests/ 아래 *.test.mjs 를 모두 node:test 로 돌린다. 외부 패키지는 쓰지 않는다.
import { readdirSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const dir = join(dirname(fileURLToPath(import.meta.url)), 'tests');
const files = readdirSync(dir).filter((f) => f.endsWith('.test.mjs')).sort().map((f) => join(dir, f));

if (!files.length) {
  console.error('scripts/tests 에 시험 파일이 없습니다.');
  process.exit(1);
}

const run = spawnSync(process.execPath, ['--test', ...files], { stdio: 'inherit' });
process.exit(run.status ?? 1);
