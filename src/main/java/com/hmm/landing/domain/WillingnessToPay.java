package com.hmm.landing.domain;

/**
 * Q3 — 지불 의향. 선택 문항이라 null 을 허용한다.
 * 말로 하는 지불 의사는 실제 결제와 다르므로 절대값이 아니라
 * 변형 간 상대 비교용으로만 쓴다.
 */
public enum WillingnessToPay {
    NONE,         // 무료가 아니면 안 쓴다
    W3000,
    W5000,
    W9900,
    W15000_PLUS
}
