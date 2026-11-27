package com.hmm.landing.exception;

public class TooManySubmitsException extends RuntimeException {
    public TooManySubmitsException() {
        super("제출이 너무 잦습니다. 잠시 후 다시 시도해주세요.");
    }
}
