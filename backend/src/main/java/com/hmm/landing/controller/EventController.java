package com.hmm.landing.controller;

import com.hmm.landing.dto.EventBatchRequest;
import com.hmm.landing.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    /**
     * 202 를 쓰는 이유: 버퍼에 담았을 뿐 아직 시트에 쓰지 않았다.
     * 클라이언트는 응답을 기다릴 필요가 없다.
     */
    @PostMapping
    public ResponseEntity<Void> collect(@Valid @RequestBody EventBatchRequest request) {
        eventService.record(request);
        return ResponseEntity.accepted().build();
    }
}
