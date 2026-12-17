/*
 * 랜딩 페이지 3종이 공통으로 쓰는 추적 스크립트.
 *
 * 기록하는 것
 *   PAGE_VIEW, CTA_CLICK, MODAL_OPEN, FORM_START, FORM_SUBMIT, FORM_ERROR
 *
 * PAGE_VIEW 로 방문 수를 센다. 방문자당 요청이 한 번 늘지만,
 * 서버가 5초/20건 단위로 묶어 시트에 쓰기 때문에 Sheets 쓰기 횟수는
 * 방문자 수가 늘어도 그대로다.
 *
 * 쓰는 법 (각 랜딩 페이지 </body> 앞)
 *   <script>window.LANDING = { api: 'https://<api-host>', variant: 'PATHLY' };</script>
 *   <script src="tracker.js"></script>
 *
 * 그 다음 추적하고 싶은 요소에 data 속성만 붙이면 된다.
 *   <button data-track="CTA_CLICK" data-track-meta="hero">사전 신청</button>
 */
(function () {
  var CONFIG = window.LANDING || {};
  var API = (CONFIG.api || '').replace(/\/$/, '');
  var VARIANT = CONFIG.variant || 'PATHLY';
  var FLUSH_SIZE = 20;
  var FLUSH_INTERVAL = 5000;

  /* ---------- 세션 id ---------- */
  // 같은 사람의 CTA 클릭과 폼 제출을 묶어 보려면 식별자가 필요하다.
  // 쿠키 대신 sessionStorage 를 쓴다 — 탭을 닫으면 사라지고, 동의 배너가 필요없다.
  function sessionId() {
    try {
      var key = 'landing_sid';
      var id = sessionStorage.getItem(key);
      if (!id) {
        id = (crypto && crypto.randomUUID) ? crypto.randomUUID()
                                           : String(Date.now()) + Math.random().toString(16).slice(2);
        sessionStorage.setItem(key, id);
      }
      return id;
    } catch (e) {
      // 시크릿 모드 등에서 sessionStorage 가 막혀도 추적이 페이지를 깨뜨리면 안 된다
      return 'nostore-' + String(Date.now());
    }
  }

  var SID = sessionId();

  /* ---------- utm ---------- */
  function params() {
    try { return new URLSearchParams(location.search); } catch (e) { return new URLSearchParams(); }
  }
  var QS = params();
  var UTM = {
    source: QS.get('utm_source') || '',
    medium: QS.get('utm_medium') || '',
    campaign: QS.get('utm_campaign') || ''
  };

  /* ---------- 버퍼 ---------- */
  var queue = [];
  var timer = null;

  function payload(events) {
    return JSON.stringify({
      sessionId: SID,
      variant: VARIANT,
      utmSource: UTM.source,
      events: events
    });
  }

  function flush() {
    if (!queue.length || !API) return;
    var events = queue.splice(0, queue.length);

    // sendBeacon 을 쓰지 않는다. application/json 본문은 CORS 사전 요청이 필요한데
    // sendBeacon 은 사전 요청을 못 해서 브라우저가 요청을 그냥 버린다.
    // keepalive 를 붙인 fetch 는 페이지가 닫혀도 전송이 유지되고 사전 요청도 정상이다.
    fetch(API + '/api/events', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: payload(events),
      keepalive: true
    }).catch(function () { /* 추적 실패는 조용히 넘긴다 */ });
  }

  function schedule() {
    if (timer) return;
    timer = setTimeout(function () { timer = null; flush(); }, FLUSH_INTERVAL);
  }

  function track(type, meta) {
    queue.push({ type: type, meta: meta ? String(meta).slice(0, 500) : null });
    // GA4 에도 같은 이벤트를 흘려두면 퍼널을 양쪽에서 교차 검증할 수 있다
    if (typeof gtag === 'function') {
      gtag('event', type.toLowerCase(), { variant: VARIANT, meta: meta || '' });
    }
    // PAGE_VIEW 는 바로 보낸다. 방문 수를 세는 신호라 유실되면 전환율 분모가 틀어지고,
    // 들어오자마자 나가는 사람일수록 기다리다 놓치기 쉽다.
    if (type === 'PAGE_VIEW' || queue.length >= FLUSH_SIZE) flush();
    else schedule();
  }

  window.landingTrack = track;

  /* ---------- 페이지 조회 ----------
     방문 수를 세는 유일한 신호다. 기기와 유입처는 meta 에 담는다
     (events 시트에는 전용 컬럼이 없다).
     고유 방문자는 session_id 를 중복 제거해서 구한다. */
  (function pageView() {
    var ua = navigator.userAgent || '';
    var ref = '';
    try {
      if (document.referrer) ref = new URL(document.referrer).hostname;
    } catch (e) { ref = ''; }

    track('PAGE_VIEW', JSON.stringify({
      device: /mobi|android|iphone|ipad/i.test(ua) ? 'mobile' : 'desktop',
      ref: ref || 'direct',
      path: location.pathname
    }));
  })();

  /* ---------- 자동 바인딩 ---------- */
  document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-track]');
    if (el) track(el.getAttribute('data-track'), el.getAttribute('data-track-meta'));
  });

  // 폼에 처음 손을 댄 순간. 폼을 열어보고 그만둔 비율을 알 수 있다.
  var started = false;
  document.addEventListener('focusin', function (e) {
    if (started) return;
    if (e.target.closest('form[data-landing-form]')) { started = true; track('FORM_START', null); }
  });

  document.addEventListener('visibilitychange', function () {
    if (document.visibilityState === 'hidden') flush();
  });
  window.addEventListener('pagehide', function () { flush(); });

  /* ---------- 폼 제출 ---------- */
  var form = document.querySelector('form[data-landing-form]');
  if (form) {
    form.addEventListener('submit', function (e) {
      e.preventDefault();
      var data = new FormData(form);
      var body = {
        variant: VARIANT,
        sessionId: SID,
        q1PrepStage: data.get('q1_prep_stage'),
        q2BlockedFreq: data.get('q2_blocked_freq'),
        q3Wtp: data.get('q3_wtp') || null,
        email: (data.get('email') || '').trim(),
        jobField: data.get('job_field') || null,
        consentRequired: data.get('consent_required') === 'on',
        consentMarketing: data.get('consent_marketing') === 'on',
        utm: UTM,
        referrer: document.referrer ? document.referrer.slice(0, 500) : null,
        hp: data.get('hp') || ''
      };

      var button = form.querySelector('[type=submit]');
      if (button) button.disabled = true;

      fetch(API + '/api/responses', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      })
        .then(function (res) {
          if (!res.ok) return res.json().then(function (err) { throw err; });
          track('FORM_SUBMIT', null);
          flush();
          form.setAttribute('hidden', '');
          var done = document.querySelector('[data-landing-done]');
          if (done) done.removeAttribute('hidden');
        })
        .catch(function (err) {
          track('FORM_ERROR', err && err.code ? err.code : 'NETWORK');
          if (button) button.disabled = false;
          var box = document.querySelector('[data-landing-error]');
          if (box) {
            box.textContent = (err && err.message) || '제출에 실패했습니다. 잠시 후 다시 시도해주세요.';
            box.removeAttribute('hidden');
          }
        });
    });
  }
})();
