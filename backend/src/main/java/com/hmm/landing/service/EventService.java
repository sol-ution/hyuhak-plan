package com.hmm.landing.service;

import com.hmm.landing.domain.TrackingEvent;
import com.hmm.landing.dto.EventBatchRequest;
import com.hmm.landing.repository.TrackingEventRepository;
import com.hmm.landing.support.SubmitRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 이벤트는 메모리에 모아 두고 한 번에 시트로 내린다.
 *
 * 들어올 때마다 쓰면 Sheets 쓰기 할당량(분당 60회/사용자)에 금방 닿는다.
 * 설문 제출은 절대 유실돼서는 안 되므로 버퍼를 타지 않고 바로 쓴다 — 여기엔 이벤트만 들어온다.
 */
@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);
    private static final int MAX_BUFFER = 2000;

    private final TrackingEventRepository repository;
    private final SubmitRateLimiter rateLimiter;
    private final int flushSize;

    private final ConcurrentLinkedQueue<TrackingEvent> buffer = new ConcurrentLinkedQueue<>();
    private final AtomicInteger size = new AtomicInteger();

    public EventService(TrackingEventRepository repository,
                        SubmitRateLimiter rateLimiter,
                        @Value("${app.events.flush-size}") int flushSize) {
        this.repository = repository;
        this.rateLimiter = rateLimiter;
        this.flushSize = flushSize;
    }

    public void record(EventBatchRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        for (EventBatchRequest.Item item : request.events()) {
            if (size.get() >= MAX_BUFFER) {
                log.warn("이벤트 버퍼가 가득 차 드롭합니다. 시트 쓰기가 막혀 있는지 확인하세요.");
                break;
            }
            buffer.add(new TrackingEvent(
                    UUID.randomUUID().toString(),
                    now,
                    request.sessionId(),
                    request.variant(),
                    item.type(),
                    request.utmSource(),
                    item.meta()
            ));
            size.incrementAndGet();
        }
        if (size.get() >= flushSize) {
            flush();
        }
    }

    @Scheduled(fixedDelayString = "${app.events.flush-interval-ms}")
    public void flushOnSchedule() {
        flush();
        rateLimiter.prune();
    }

    public synchronized void flush() {
        if (buffer.isEmpty()) {
            return;
        }
        List<TrackingEvent> batch = new ArrayList<>();
        TrackingEvent event;
        while ((event = buffer.poll()) != null) {
            batch.add(event);
            size.decrementAndGet();
        }
        try {
            repository.saveAll(batch);
        } catch (RuntimeException e) {
            // 이벤트는 분석 보조 데이터다. 실패했다고 설문 경로를 막지 않는다.
            log.error("이벤트 {}건 적재 실패", batch.size(), e);
        }
    }
}
