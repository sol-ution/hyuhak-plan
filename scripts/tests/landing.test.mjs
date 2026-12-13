// 랜딩 3종(frontend/*.html)이 백엔드와 맞물리는지, 세 페이지의 문항이 같은지 검사한다.
// 문항이 페이지마다 다르면 variant 비교가 성립하지 않는다(backend/README.md 7절).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..', '..');
const read = (p) => readFileSync(join(root, p), 'utf8');

const PAGES = { 'pathly.html': 'PATHLY', 'planmate.html': 'PLANMATE', 'pace.html': 'PACE' };
const html = Object.fromEntries(Object.keys(PAGES).map((f) => [f, read(`frontend/${f}`)]));

// enum 상수 이름만 뽑는다 (주석 제외)
function enumValues(file) {
  const body = read(`backend/src/main/java/com/hmm/landing/domain/${file}`);
  const inner = body.slice(body.indexOf('{') + 1, body.lastIndexOf('}'));
  return inner.replace(/\/\/.*$/gm, '').split(',').map((s) => s.trim()).filter(Boolean);
}

function formOf(page) {
  const m = page.match(/<form data-landing-form[\s\S]*?<\/form>/g);
  assert.ok(m, 'form[data-landing-form] 이 없다');
  assert.equal(m.length, 1, '신청 폼은 페이지에 하나만 있어야 한다 — tracker.js 는 첫 폼만 본다');
  return m[0];
}

function inputs(form) {
  return [...form.matchAll(/<input\b([^>]*)>/g)].map(([, attrs]) => ({
    type: attrs.match(/type="([^"]+)"/)?.[1],
    name: attrs.match(/name="([^"]+)"/)?.[1],
    value: attrs.match(/value="([^"]+)"/)?.[1],
  }));
}

const radioValues = (form, name) => inputs(form).filter((i) => i.name === name).map((i) => i.value);
const strip = (s) => s.replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim();

// 문항 문구: legend 와 보기 문구를 순서대로
function questionText(form) {
  return {
    legends: [...form.matchAll(/<legend>([\s\S]*?)<\/legend>/g)].map((m) => strip(m[1])),
    options: [...form.matchAll(/<label class="option">([\s\S]*?)<\/label>/g)].map((m) => strip(m[1])),
  };
}

for (const [file, variant] of Object.entries(PAGES)) {
  test(`${file}: variant 와 API 주소`, () => {
    const cfg = html[file].match(/window\.LANDING\s*=\s*\{([^}]*)\}/);
    assert.ok(cfg, 'window.LANDING 설정이 없다');
    assert.match(cfg[1], new RegExp(`variant:\\s*'${variant}'`));
    assert.match(cfg[1], /api:\s*'https:\/\/hyuhak-plan-production\.up\.railway\.app'/);
    assert.ok(enumValues('Variant.java').includes(variant), `${variant} 가 Variant enum 에 없다`);
  });

  test(`${file}: 보기 값이 서버 enum 과 같다`, () => {
    const form = formOf(html[file]);
    assert.deepEqual([...radioValues(form, 'q1_prep_stage')].sort(), enumValues('PrepStage.java').sort());
    assert.deepEqual([...radioValues(form, 'q2_blocked_freq')].sort(), enumValues('BlockedFrequency.java').sort());
  });

  test(`${file}: 필수 입력칸과 동의 항목`, () => {
    const names = inputs(formOf(html[file])).map((i) => i.name);
    for (const n of ['email', 'consent_required', 'consent_marketing', 'hp']) {
      assert.ok(names.includes(n), `${n} 입력칸이 없다`);
    }
    assert.match(html[file], /data-landing-done/, '제출 완료 화면(data-landing-done)이 없다');
    assert.match(html[file], /data-landing-error/, '서버 오류 표시칸(data-landing-error)이 없다');
  });

  test(`${file}: 폼 name 은 tracker.js 가 읽는 키만 쓴다`, () => {
    const tracker = read('frontend/assets/tracker.js');
    const keys = new Set([...tracker.matchAll(/data\.get\('([^']+)'\)/g)].map((m) => m[1]));
    for (const { name } of inputs(formOf(html[file]))) {
      assert.ok(keys.has(name), `tracker.js 가 읽지 않는 name: ${name}`);
    }
  });

  test(`${file}: landing.js 를 tracker.js 보다 먼저 불러온다`, () => {
    const a = html[file].indexOf('src="assets/landing.js"');
    const b = html[file].indexOf('src="assets/tracker.js"');
    assert.ok(a > 0 && b > 0, '두 스크립트 중 하나가 없다');
    assert.ok(a < b, 'landing.js 의 검사가 먼저 돌아야 빈 폼이 서버로 가지 않는다');
  });

  test(`${file}: 모달을 여는 버튼은 CTA_CLICK 도 남긴다`, () => {
    const openers = [...html[file].matchAll(/<button\b[^>]*data-open-flow[^>]*>/g)].map((m) => m[0]);
    assert.ok(openers.length > 0, 'data-open-flow 버튼이 없다');
    for (const b of openers) assert.match(b, /data-track="CTA_CLICK"/, b);
  });
}

test('세 페이지의 문항·보기 문구가 같다', () => {
  const [first, ...rest] = Object.keys(PAGES);
  const base = questionText(formOf(html[first]));
  assert.equal(base.legends.length, 2);
  assert.equal(base.options.length, 9);
  for (const f of rest) assert.deepEqual(questionText(formOf(html[f])), base, `${f} 문항이 ${first} 와 다르다`);
});

test('세 페이지의 입력칸(name·type·value)이 같다', () => {
  const [first, ...rest] = Object.keys(PAGES);
  const base = inputs(formOf(html[first]));
  for (const f of rest) assert.deepEqual(inputs(formOf(html[f])), base, `${f} 입력칸이 ${first} 와 다르다`);
});

test('frontend/assets/tracker.js 는 backend/web/tracker.js 와 같다', () => {
  // 프런트는 frontend/ 만 배포되므로 사본을 둔다. 원본이 바뀌면 사본도 같이 바꿔야 한다.
  assert.equal(read('frontend/assets/tracker.js'), read('backend/web/tracker.js'));
});
