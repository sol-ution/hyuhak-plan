package com.hmm.landing.repository.sheets;

import com.hmm.landing.domain.TrackingEvent;
import com.hmm.landing.repository.TrackingEventRepository;
import com.hmm.landing.sheets.SheetsClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SheetsTrackingEventRepository implements TrackingEventRepository {

    private final SheetsClient sheets;
    private final String range;

    public SheetsTrackingEventRepository(SheetsClient sheets,
                                         @Value("${app.sheets.events-range}") String range) {
        this.sheets = sheets;
        this.range = range;
    }

    @Override
    public void saveAll(List<TrackingEvent> events) {
        sheets.append(range, events.stream().map(TrackingEvent::toRow).toList());
    }
}
