/*
 * 랜딩 페이지 3종이 공통으로 쓰는 추적 스크립트.
 *
 * 역할 분담
 *   GA4   : page_view, 유입 경로, 기기, 스크롤 깊이  (자동 수집)
 *   이 파일: CTA_CLICK, MODAL_OPEN, FORM_START, FORM_SUBMIT, FORM_ERROR
 *
 * page_view 를 여기서 보내지 않는 게 핵심이다. 방문자당 이벤트가 4~5건에서
 * 1~2건으로 줄어서 Sheets 쓰기 할당량에 걸리지 않는다.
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

  function flush(useBeacon) {
    if (!queue.length || !API) return;
    var events = queue.splice(0, queue.length);
    var body = payload(events);
    var url = API + '/api/events';

    // 이탈 직전에는 fetch 가 취소될 수 있다. sendBeacon 은 브라우저가 끝까지 보내준다.
    if (useBeacon && navigator.sendBeacon) {
      navigator.sendBeacon(url, new Blob([body], { type: 'application/json' }));
      return;
    }
    fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: body,
      keepalive: true
    }).catch(function () { /* 추적 실패는 조용히 넘긴다 */ });
  }

  function schedule() {
    if (timer) return;
    timer = setTimeout(function () { timer = null; flush(false); }, FLUSH_INTERVAL);
  }

  function track(type, meta) {
    queue.push({ type: type, meta: meta ? String(meta).slice(0, 500) : null });
    // GA4 에도 같은 이벤트를 흘려두면 퍼널을 양쪽에서 교차 검증할 수 있다
    if (typeof gtag === 'function') {
      gtag('event', type.toLowerCase(), { variant: VARIANT, meta: meta || '' });
    }
    if (queue.length >= FLUSH_SIZE) flush(false);
    else schedule();
  }

  window.landingTrack = track;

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
    if (document.visibilityState === 'hidden') flush(true);
  });
  window.addEventListener('pagehide', function () { flush(true); });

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
          flush(false);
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
