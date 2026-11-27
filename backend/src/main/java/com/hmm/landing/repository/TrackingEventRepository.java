package com.hmm.landing.repository;

import com.hmm.landing.domain.TrackingEvent;

import java.util.List;

public interface TrackingEventRepository {
    void saveAll(List<TrackingEvent> events);
}
