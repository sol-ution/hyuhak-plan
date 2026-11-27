package com.hmm.landing.dto;

import com.hmm.landing.domain.BlockedFrequency;
import com.hmm.landing.domain.PrepStage;
import com.hmm.landing.domain.Variant;
import com.hmm.landing.domain.WillingnessToPay;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResponseCreateRequest(

        @NotNull(message = "variant 는 필수입니다")
        Variant variant,

        @NotBlank(message = "sessionId 는 필수입니다")
        @Size(max = 64)
        String sessionId,

        @NotNull(message = "1번 문항에 답해주세요")
        PrepStage q1PrepStage,

        @NotNull(message = "2번 문항에 답해주세요")
        BlockedFrequency q2BlockedFreq,

        /** 선택 문항 */
        WillingnessToPay q3Wtp,

        @NotBlank(message = "이메일은 필수입니다")
        @Email(message = "이메일 형식이 올바르지 않습니다")
        @Size(max = 254)
        String email,

        @Size(max = 200)
        String jobField,

        /** 개인정보 수집·이용 필수 동의 */
        boolean consentRequired,

        /** 마케팅 수신 선택 동의 */
        boolean consentMarketing,

        Utm utm,

        @Size(max = 500)
        String referrer,

        /** 허니팟. 사람이면 비어 있어야 한다. */
        String hp
) {
    public record Utm(
            @Size(max = 100) String source,
            @Size(max = 100) String medium,
            @Size(max = 100) String campaign
    ) {
        public static final Utm EMPTY = new Utm(null, null, null);
    }

    public Utm utmOrEmpty() {
        return utm == null ? Utm.EMPTY : utm;
    }
}
