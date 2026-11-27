package com.hmm.landing.domain;

/**
 * 퍼널 이벤트.
 * PAGE_VIEW 는 GA4 가 맡으므로 여기에 두지 않는다 — Sheets 할당량을 아끼기 위함.
 */
public enum EventType {
    CTA_CLICK,
    MODAL_OPEN,
    FORM_START,
    FORM_SUBMIT,
    FORM_ERROR
}
