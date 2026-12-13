# frontend

랜딩 페이지 3종. 빌드 없는 HTML·CSS·JS 이고, 이 폴더가 그대로 정적 호스팅(Vercel)에 올라간다.

| 파일 | variant |
|---|---|
| `pathly.html` | PATHLY — 맞춤 계획표 매칭형 |
| `planmate.html` | PLANMATE — 계획표 공유 커뮤니티형 |
| `pace.html` | PACE — 목표 모임형 |

```
assets/
├── flow.css     신청 모달 공통 스타일 (색은 페이지마다 CSS 변수로)
├── landing.js   모달 열기·단계 이동·빈 답 막기
└── tracker.js   backend/web/tracker.js 사본 — 제출(POST /api/responses)과 이벤트 전송
```

## 지켜야 할 것

- **문항은 세 페이지가 같아야 한다.** 다르면 variant 비교가 성립하지 않는다. 바꿀 때는 세 파일을 같이 바꾼다.
  `node scripts/test_all.mjs` 가 문항·입력칸이 같은지, 보기 값이 서버 enum 과 맞는지 검사한다.
- 폼 `name` 은 `tracker.js` 가 읽는 키다. 바꾸지 않는다.
- `landing.js` 는 `tracker.js` 보다 먼저 불러야 한다. 먼저 검사해야 빈 폼이 서버로 가지 않는다.
- `tracker.js` 는 사본이다. 원본(`backend/web/tracker.js`)이 바뀌면 같이 복사한다. 시험이 둘이 같은지 본다.

## 로컬에서 보기

서버 CORS 기본값이 `http://localhost:5500`, `http://127.0.0.1:5500` 이라 5500 포트로 띄워야 제출이 된다.

```bash
cd frontend
python -m http.server 5500     # 또는 VS Code Live Server
# http://127.0.0.1:5500/pathly.html
```

로컬에서 제출하면 실제 시트에 한 행이 쌓인다. 시험 제출은 지워두자.
