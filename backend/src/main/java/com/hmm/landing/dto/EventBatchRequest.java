package com.hmm.landing.dto;

import com.hmm.landing.domain.EventType;
import com.hmm.landing.domain.Variant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 클라이언트가 이벤트를 모아 한 번에 보낸다. 건당 호출하면 할당량이 금방 찬다. */
public record EventBatchRequest(

        @NotBlank @Size(max = 64)
        String sessionId,

        Variant variant,

        @Size(max = 100)
        String utmSource,

        @NotEmpty @Size(max = 50)
        List<@Valid Item> events
) {
    public record Item(
            @NotNull EventType type,
            @Size(max = 500) String meta
    ) {}
}
