package com.hmm.landing.dto;

import java.time.OffsetDateTime;

public record ResponseCreateResult(String responseId, OffsetDateTime receivedAt) {
}
