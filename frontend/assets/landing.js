/*
 * 랜딩 3종이 공통으로 쓰는 신청 모달.
 *
 * 폼 제출(POST /api/responses)과 이벤트 전송은 tracker.js 가 맡는다.
 * 이 파일은 모달을 열고 닫고, 문항을 한 단계씩 보여주고,
 * 빈 답이 서버로 가기 전에 화면에서 먼저 막는 일만 한다.
 *
 * 반드시 tracker.js 보다 먼저 불러야 한다.
 * 같은 폼에 붙은 submit 리스너는 등록 순서대로 돌기 때문에,
 * 여기서 먼저 검사하고 막아야 tracker.js 가 빈 폼을 보내지 않는다.
 *
 * 쓰는 법
 *   모달을 여는 버튼에 data-open-flow 를 붙인다. data-track 과 함께 쓰면 CTA 클릭도 남는다.
 *   <button data-open-flow data-track="CTA_CLICK" data-track-meta="hero">신청</button>
 */
(function () {
  var overlay = document.querySelector('[data-flow-overlay]');
  var form = document.querySelector('form[data-landing-form]');
  var done = document.querySelector('[data-landing-done]');
  if (!overlay || !form) return;

  var steps = Array.prototype.slice.call(form.querySelectorAll('[data-step]'));
  var current = 0;
  var lastTrigger = null;

  var EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  function track(type, meta) {
    if (typeof window.landingTrack === 'function') window.landingTrack(type, meta);
  }

  function hideErrors(scope) {
    scope.querySelectorAll('[data-field-error], [data-landing-error]').forEach(function (el) {
      el.hidden = true;
    });
  }

  function show(index) {
    current = index;
    steps.forEach(function (step, i) { step.hidden = i !== index; });
    hideErrors(steps[index]);
    var first = steps[index].querySelector('input:checked, input:not([type=hidden]):not([tabindex="-1"])');
    if (first) first.focus({ preventScroll: true });
  }

  // 한 단계 안의 필수 항목이 다 채워졌는지. 첫 번째로 빠진 항목의 오류만 보여준다.
  function validate(step) {
    hideErrors(step);
    var problem = null;

    step.querySelectorAll('fieldset[data-required]').forEach(function (set) {
      if (!problem && !set.querySelector('input:checked')) problem = set;
    });

    var email = step.querySelector('input[name=email]');
    if (!problem && email && !EMAIL.test(email.value.trim())) problem = email.closest('[data-field]');

    var consent = step.querySelector('input[name=consent_required]');
    if (!problem && consent && !consent.checked) problem = consent.closest('[data-field]');

    if (!problem) return true;
    var msg = problem.querySelector('[data-field-error]');
    if (msg) msg.hidden = false;
    var input = problem.querySelector('input');
    if (input) input.focus({ preventScroll: true });
    return false;
  }

  function open(trigger) {
    lastTrigger = trigger || null;
    // 이미 제출을 끝낸 뒤 다시 연 경우: 처음 상태로 돌린다
    if (form.hidden) {
      form.reset();
      form.hidden = false;
      if (done) done.hidden = true;
      var submit = form.querySelector('[type=submit]');
      if (submit) submit.disabled = false;
    }
    overlay.hidden = false;
    document.body.style.overflow = 'hidden';
    show(0);
    track('MODAL_OPEN', trigger ? trigger.getAttribute('data-track-meta') : null);
  }

  function close() {
    overlay.hidden = true;
    document.body.style.overflow = '';
    if (lastTrigger) lastTrigger.focus({ preventScroll: true });
  }

  window.landingFlow = { open: open, close: close };

  document.addEventListener('click', function (e) {
    var trigger = e.target.closest('[data-open-flow]');
    if (trigger) { e.preventDefault(); open(trigger); return; }
    if (e.target.closest('[data-flow-close]') || e.target === overlay) { close(); return; }
    if (e.target.closest('[data-next]') && validate(steps[current])) show(current + 1);
    if (e.target.closest('[data-prev]') && current > 0) show(current - 1);
  });

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && !overlay.hidden) close();
  });

  // 답을 고르면 그 문항의 오류 문구는 바로 지운다
  form.addEventListener('change', function (e) {
    var field = e.target.closest('fieldset, [data-field]');
    if (field) field.querySelectorAll('[data-field-error]').forEach(function (el) { el.hidden = true; });
  });

  // 엔터로 다음 단계 넘어가기. 마지막 단계에서만 실제로 제출된다.
  form.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter' || e.target.tagName === 'BUTTON') return;
    if (current < steps.length - 1) {
      e.preventDefault();
      if (validate(steps[current])) show(current + 1);
    }
  });

  form.addEventListener('submit', function (e) {
    // 앞 단계에서 빠진 답이 있으면 그 단계로 돌려보낸다
    for (var i = 0; i < steps.length; i++) {
      if (!validate(steps[i])) {
        e.preventDefault();
        e.stopImmediatePropagation();
        if (i !== current) { show(i); validate(steps[i]); }
        return;
      }
    }
  });
})();
