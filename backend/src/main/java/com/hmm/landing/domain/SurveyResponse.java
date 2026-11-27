package com.hmm.landing.domain;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * responses 시트 한 행에 대응하는 도메인 객체.
 * 컬럼 순서는 toRow() 가 유일한 기준이다 — 시트 헤더와 반드시 함께 바꿀 것.
 */
public record SurveyResponse(
        String responseId,
        OffsetDateTime createdAt,
        Variant variant,
        String sessionId,
        PrepStage q1PrepStage,
        BlockedFrequency q2BlockedFreq,
        String email,
        String jobField,
        boolean consentRequired,
        boolean consentMarketing,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        String referrer,
        String device,
        String ipHash,
        WillingnessToPay q3Wtp
) {

    /** A열부터 Q열까지, 시트에 쓰는 순서 그대로. */
    public List<Object> toRow() {
        List<Object> row = new ArrayList<>(17);
        row.add(responseId);                                              // A
        row.add(createdAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)); // B
        row.add(variant.name());                                          // C
        row.add(sessionId);                                               // D
        row.add(q1PrepStage.name());                                      // E
        row.add(q2BlockedFreq.name());                                    // F
        row.add(email);                                                   // G
        row.add(nullToEmpty(jobField));                                   // H
        row.add(String.valueOf(consentRequired));                         // I
        row.add(String.valueOf(consentMarketing));                        // J
        row.add(nullToEmpty(utmSource));                                  // K
        row.add(nullToEmpty(utmMedium));                                  // L
        row.add(nullToEmpty(utmCampaign));                                // M
        row.add(nullToEmpty(referrer));                                   // N
        row.add(nullToEmpty(device));                                     // O
        row.add(nullToEmpty(ipHash));                                     // P
        row.add(q3Wtp == null ? "" : q3Wtp.name());                       // Q
        return row;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
