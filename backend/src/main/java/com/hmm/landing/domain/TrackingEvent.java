package com.hmm.landing.domain;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** events 시트 한 행. */
public record TrackingEvent(
        String eventId,
        OffsetDateTime createdAt,
        String sessionId,
        Variant variant,
        EventType eventType,
        String utmSource,
        String metaJson
) {

    /** A열부터 G열까지. */
    public List<Object> toRow() {
        List<Object> row = new ArrayList<>(7);
        row.add(eventId);                                                  // A
        row.add(createdAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));  // B
        row.add(sessionId);                                                // C
        row.add(variant == null ? "" : variant.name());                    // D
        row.add(eventType.name());                                         // E
        row.add(utmSource == null ? "" : utmSource);                       // F
        row.add(metaJson == null ? "" : metaJson);                         // G
        return row;
    }
}
