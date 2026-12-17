# hmm-landing-backend

랜딩 페이지 3종(Pathly / Planmate / PACE)의 설문·이메일 수집 백엔드.
Spring Boot + Google Sheets.

회원가입은 없다. 받는 건 설문 2문항과 이메일, 그리고 퍼널 이벤트뿐이다.

---

## 1. 무엇을 하는 서버인가

```
랜딩 페이지 (정적 호스팅)
  │
  └─ POST /api/responses ─┐
     POST /api/events ────┤
                          ▼
                   Spring Boot
                          │  Sheets API v4 values.append
                          ▼
                   Google Spreadsheet
                     responses / events / dashboard
```

GA4 는 쓰지 않는다. 방문 수도 `PAGE_VIEW` 이벤트로 시트에 쌓는다.
방문자당 이벤트는 한 건 늘지만, 서버가 5초/20건 단위로 묶어 쓰기 때문에 시트 쓰기 횟수는 방문자 수와 무관하다.

### 계층
```
controller → service → repository(인터페이스) → repository.sheets(구현체) → SheetsClient
```
나중에 MySQL 로 옮길 때 `SurveyResponseRepository` 를 새로 구현하면 끝이다. Service 는 안 건드린다.

---

## 2. 준비 — 구글 쪽 설정

서비스 계정은 이미 만들어져 있다.

```
hmm-523@hmm-project-516011.iam.gserviceaccount.com
```

### 2-1. 스프레드시트를 서비스 계정에 공유

1. 새 스프레드시트를 만든다.
2. 우측 상단 **공유** → 위 이메일 주소를 붙여넣고 **편집자** 로 지정 → 공유.
   - 이 단계를 빼먹으면 모든 쓰기가 403 으로 떨어진다. 가장 흔한 실수다.
3. URL 에서 스프레드시트 ID 를 복사한다.
   `https://docs.google.com/spreadsheets/d/`**`여기가_ID`**`/edit`

### 2-2. 시트 3개와 헤더 만들기

시트 이름(탭 이름)은 정확히 `responses`, `events`, `dashboard` 여야 한다.

**`responses` 시트 1행** — A열부터 순서대로:

| A | B | C | D | E | F | G | H | I |
|---|---|---|---|---|---|---|---|---|
| response_id | created_at | variant | session_id | q1_prep_stage | q2_blocked_freq | email | job_field | consent_required |

| J | K | L | M | N | O | P | Q |
|---|---|---|---|---|---|---|---|
| consent_marketing | utm_source | utm_medium | utm_campaign | referrer | device | ip_hash | q3_wtp |

**`events` 시트 1행**:

| A | B | C | D | E | F | G |
|---|---|---|---|---|---|---|
| event_id | created_at | session_id | variant | event_type | utm_source | meta_json |

컬럼 순서의 유일한 기준은 `SurveyResponse.toRow()` 와 `TrackingEvent.toRow()` 다.
시트 헤더를 바꿀 거면 그 메서드도 같이 바꿔야 한다.

### 2-3. API 사용 설정

GCP 콘솔에서 해당 프로젝트(`hmm-project-516011`)의 **Google Sheets API** 를 사용 설정한다.

### 2-4. 키 파일

서비스 계정의 JSON 키를 내려받아 둔다. **이 파일은 절대 깃에 올리지 않는다.**
`.gitignore` 가 `service-account*.json`, `credentials*.json`, `.env` 를 막아두긴 했지만, 확인하고 넘어가자.

---

## 3. 실행

```bash
cp .env.example .env     # 값을 채운다
```

| 환경변수 | 설명 |
|---|---|
| `SHEETS_SPREADSHEET_ID` | 2-1 에서 복사한 ID |
| `GOOGLE_CREDENTIALS` | 서비스 계정 JSON **전문**, 또는 그 파일의 경로 |
| `CORS_ALLOWED_ORIGINS` | 랜딩 페이지가 뜨는 도메인. 쉼표로 구분 |
| `IP_HASH_SALT` | 임의의 긴 문자열. 배포 전에 꼭 바꿀 것 |

```bash
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
curl localhost:8080/healthz    # {"status":"ok"}
```

로컬에서 시트 쓰기까지 확인:

```bash
curl -X POST localhost:8080/api/responses \
  -H 'Content-Type: application/json' \
  -d '{
    "variant": "PATHLY",
    "sessionId": "local-test",
    "q1PrepStage": "GOAL_ONLY",
    "q2BlockedFreq": "OFTEN",
    "email": "test@example.com",
    "consentRequired": true,
    "consentMarketing": false
  }'
```

`responses` 시트에 한 행이 붙으면 성공이다.

---

## 4. API

### `POST /api/responses` → `201`
설문 + 이메일. 한 번 제출하면 한 행이 쌓인다.

필수: `variant`(PATHLY|PLANMATE|PACE), `sessionId`, `q1PrepStage`, `q2BlockedFreq`, `email`, `consentRequired=true`
선택: `q3Wtp`, `jobField`, `consentMarketing`, `utm{source,medium,campaign}`, `referrer`, `hp`(허니팟)

```json
{ "responseId": "…", "receivedAt": "2026-11-27T21:00:00+09:00" }
```

에러: `400 VALIDATION_FAILED` / `400 CONSENT_REQUIRED` / `429 TOO_MANY_SUBMITS` / `502 STORAGE_UNAVAILABLE`

### `POST /api/events` → `202`
퍼널 이벤트. 클라이언트가 모아서 한 번에 보낸다.
`202` 인 이유는 버퍼에 담기만 했기 때문이다 — 5초 또는 20건마다 시트로 내려간다.

`eventType`: `PAGE_VIEW`, `CTA_CLICK`, `MODAL_OPEN`, `FORM_START`, `FORM_SUBMIT`, `FORM_ERROR`
`PAGE_VIEW` 의 meta 에는 기기·유입처·경로가 담긴다 — `{"device":"desktop","ref":"direct","path":"/pathly.html"}`
봇·링크 미리보기 크롤러도 `PAGE_VIEW` 를 남길 수 있다 (GA4 처럼 걸러주지 않는다).

### `GET /healthz` → `200`

---

## 5. 랜딩 페이지에 붙이기

각 페이지 `</body>` 앞:

```html
<script>
  window.LANDING = { api: 'https://<api-host>', variant: 'PATHLY' };  // 페이지별로 바꾼다
</script>
<script src="tracker.js"></script>
```

폼은 `web/form-snippet.html` 을 그대로 쓴다. `name` 속성이 `tracker.js` 가 읽는 키라 바꾸면 안 된다.
추적하고 싶은 버튼에는 속성만 붙이면 된다:

```html
<button data-track="CTA_CLICK" data-track-meta="hero">사전 신청</button>
```

---

## 6. 대시보드 수식

`dashboard` 시트에 넣어두면 제출이 들어오는 대로 갱신된다.

```
=COUNTIFS(events!E:E,"PAGE_VIEW")                                   전체 방문
=COUNTIFS(events!D:D,"PATHLY",events!E:E,"PAGE_VIEW")               변형별 방문
=COUNTA(UNIQUE(FILTER(events!C:C,events!E:E="PAGE_VIEW")))          고유 방문자 (session_id 중복 제거)
=COUNTIFS(responses!C:C,"PATHLY")                                   변형별 제출 수
=COUNTIFS(events!D:D,"PATHLY",events!E:E,"CTA_CLICK")               변형별 CTA 클릭
=COUNTIFS(responses!C:C,"PATHLY")/COUNTIFS(events!D:D,"PATHLY",events!E:E,"CTA_CLICK")   폼 제출률
=COUNTIFS(responses!C:C,"PATHLY",responses!E:E,"GOAL_ONLY")         변형×1번 문항 교차
=COUNTIFS(responses!F:F,"OFTEN")                                    문제 경험 "자주"
```

---

## 7. 지금 설계에서 비워둔 것

- **지불 의향 문항.** 실험 목적이 수요 검증이라면 결국 필요하다. `q3_wtp`(Q열)와 `WillingnessToPay` 는 이미 만들어뒀으니, 넣기로 하면 `form-snippet.html` 의 주석만 풀면 된다. 스키마는 그대로다.
- **세 폼의 통일.** 현재 랜딩 3종의 모달 폼이 서로 다르다. 문항이 다르면 variant 비교가 성립하지 않는다. 디자인만 다르게 하고 문항은 같게 가야 한다.
- **인증.** 공개 엔드포인트다. 허니팟·레이트 리밋으로 막고 있지만 작정한 공격은 못 막는다. 300명 규모 실험에는 과한 대비라 뺐다.
- **이메일 중복 체크.** 같은 이메일이 두 번 들어올 수 있다. 분석할 때 시트에서 중복 제거하는 쪽이 싸다.
- **이벤트 유실.** 서버가 죽으면 버퍼에 있던 이벤트는 사라진다. 분석 보조 데이터라 그냥 감수했다. 설문 제출은 버퍼를 안 타고 바로 쓴다.
- **파기.** 보유 기간 6개월을 명시했으니 실제로 지워야 한다. 캘린더에 적어두자.

---

## 8. 구조

```
src/main/java/com/hmm/landing/
├── LandingApplication.java
├── config/WebConfig.java                 CORS
├── controller/
│   ├── ResponseController.java           POST /api/responses
│   ├── EventController.java              POST /api/events
│   └── HealthController.java             GET  /healthz
├── service/
│   ├── SurveyService.java                동의 검사, 허니팟, 레이트 리밋, 저장
│   └── EventService.java                 버퍼링 + 주기적 flush
├── repository/
│   ├── SurveyResponseRepository.java     ← MySQL 로 옮길 때 갈아끼우는 지점
│   ├── TrackingEventRepository.java
│   └── sheets/…                          Sheets 구현체
├── sheets/
│   ├── GoogleAccessTokenProvider.java    JWT(RS256) → OAuth2 토큰, 외부 라이브러리 없음
│   └── SheetsClient.java                 values.append 만 감싼다
├── domain/                               SurveyResponse, TrackingEvent, enum 5개
├── dto/                                  요청/응답/에러
├── support/
│   ├── ClientHash.java                   IP 해시, 기기 판별
│   └── SubmitRateLimiter.java
└── exception/                            GlobalExceptionHandler 포함

web/
├── tracker.js                            랜딩 3종 공통
└── form-snippet.html                     3종에 동일하게 붙일 폼
```
