package com.hmm.landing.domain;

/**
 * 퍼널 이벤트.
 *
 * PAGE_VIEW 는 방문 수를 세는 데 쓴다. GA4 를 쓰지 않으므로 여기서 받는다.
 * 방문자당 이벤트가 한 건 늘지만, 서버가 5초/20건 단위로 묶어 쓰기 때문에
 * Sheets 쓰기 횟수 자체는 방문자 수와 무관하게 유지된다.
 */
public enum EventType {
    PAGE_VIEW,
    CTA_CLICK,
    MODAL_OPEN,
    FORM_START,
    FORM_SUBMIT,
    FORM_ERROR
}
