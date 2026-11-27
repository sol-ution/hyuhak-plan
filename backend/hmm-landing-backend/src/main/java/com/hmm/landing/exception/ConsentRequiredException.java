package com.hmm.landing.exception;

/** 개인정보 수집·이용 필수 동의가 없으면 저장하지 않는다. */
public class ConsentRequiredException extends RuntimeException {
    public ConsentRequiredException() {
        super("개인정보 수집·이용에 동의해야 제출할 수 있습니다.");
    }
}
