/**
 * 휴학 계획표 공유 — Fake door 응답 수집 백엔드
 *
 * 하는 일: 랜딩 페이지가 보낸 응답을 구글 시트에 한 줄씩 쌓습니다.
 * 비용/제한: 무료, 건수 제한 없음.
 *
 * ── 설치 (약 5분) ─────────────────────────────────────────
 * 1. 구글 드라이브에서 새 스프레드시트를 만듭니다. (이름 예: 휴학 대기자)
 * 2. 상단 메뉴 [확장 프로그램] → [Apps Script] 를 엽니다.
 * 3. 편집기에 있던 내용을 지우고, 이 파일 전체를 붙여넣고 저장합니다.
 * 4. 오른쪽 위 [배포] → [새 배포] 를 누릅니다.
 * 5. 톱니바퀴 → 유형 [웹 앱] 을 고르고
 *      - 실행 계정        : 나
 *      - 액세스 권한이 있는 사용자 : 모든 사용자   ← 반드시 이걸로
 *    설정 후 [배포] 를 누릅니다.
 * 6. 권한 승인을 묻습니다. [고급] → [<프로젝트 이름>(으)로 이동] → [허용].
 *    ("확인되지 않은 앱" 경고는 본인이 만든 스크립트라 정상입니다.)
 * 7. 나온 '웹 앱 URL' 을 복사합니다.
 *    https://script.google.com/macros/s/AKfy....../exec  형태입니다.
 * 8. index.html 아래쪽 var ENDPOINT = ""; 안에 그 URL을 붙여넣습니다.
 *
 * ※ 코드를 고친 뒤에는 [배포] → [배포 관리] → 연필 → 버전 '새 버전' → [배포]
 *    를 해야 반영됩니다. URL은 그대로 유지됩니다.
 * ─────────────────────────────────────────────────────────
 */

var HEADERS = [
  '받은시각', '이메일', '상태', '궁금한축', '공유의향', '한줄목표', '유입경로', '체류초'
];

function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);              // 동시 제출이 겹쳐도 줄이 섞이지 않게

  try {
    var data = JSON.parse(e.postData.contents);
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];

    if (sheet.getLastRow() === 0) {
      sheet.appendRow(HEADERS);
      sheet.getRange(1, 1, 1, HEADERS.length).setFontWeight('bold');
      sheet.setFrozenRows(1);
    }

    sheet.appendRow([
      new Date(),
      String(data.email  || ''),
      String(data.status || ''),
      String(data.axis   || ''),
      String(data.supply || ''),
      String(data.plan   || ''),
      String(data.source || ''),
      Number(data.seconds) || ''
    ]);

    return json({ ok: true });

  } catch (err) {
    return json({ ok: false, error: String(err) });
  } finally {
    lock.releaseLock();
  }
}

/** 브라우저에서 URL을 그냥 열었을 때 살아있는지 확인용 */
function doGet() {
  return json({ ok: true, message: 'alive' });
}

function json(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

/**
 * 설치가 잘 됐는지 확인하는 테스트.
 * 편집기 상단에서 함수를 'testAppend' 로 고르고 실행하면
 * 시트에 테스트 줄이 하나 들어갑니다. 확인 후 그 줄은 지우세요.
 */
function testAppend() {
  doPost({ postData: { contents: JSON.stringify({
    email: 'test@example.com', status: '휴학중', axis: '학과',
    supply: '공유가능', plan: '설치 테스트', source: '(테스트)', seconds: 0
  })}});
}
