package com.hmm.landing.service;

import com.hmm.landing.domain.SurveyResponse;
import com.hmm.landing.dto.ResponseCreateRequest;
import com.hmm.landing.dto.ResponseCreateResult;
import com.hmm.landing.exception.ConsentRequiredException;
import com.hmm.landing.exception.TooManySubmitsException;
import com.hmm.landing.repository.SurveyResponseRepository;
import com.hmm.landing.support.ClientHash;
import com.hmm.landing.support.SubmitRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class SurveyService {

    private static final Logger log = LoggerFactory.getLogger(SurveyService.class);

    private final SurveyResponseRepository repository;
    private final ClientHash clientHash;
    private final SubmitRateLimiter rateLimiter;

    public SurveyService(SurveyResponseRepository repository,
                         ClientHash clientHash,
                         SubmitRateLimiter rateLimiter) {
        this.repository = repository;
        this.clientHash = clientHash;
        this.rateLimiter = rateLimiter;
    }

    public ResponseCreateResult submit(ResponseCreateRequest request, HttpServletRequest http) {
        if (!request.consentRequired()) {
            throw new ConsentRequiredException();
        }

        // 허니팟: 사람은 화면에 안 보이는 칸을 채우지 않는다.
        // 봇이면 조용히 성공을 돌려주고 저장은 하지 않는다 — 막혔다는 걸 알려주면 우회한다.
        String ipHash = clientHash.of(http);
        if (request.hp() != null && !request.hp().isBlank()) {
            log.info("허니팟에 걸린 제출 ipHash={}", ipHash);
            return new ResponseCreateResult(UUID.randomUUID().toString(), OffsetDateTime.now());
        }

        if (!rateLimiter.allow(ipHash)) {
            throw new TooManySubmitsException();
        }

        ResponseCreateRequest.Utm utm = request.utmOrEmpty();
        SurveyResponse response = new SurveyResponse(
                UUID.randomUUID().toString(),
                OffsetDateTime.now(),
                request.variant(),
                request.sessionId(),
                request.q1PrepStage(),
                request.q2BlockedFreq(),
                request.email().trim().toLowerCase(),
                request.jobField(),
                request.consentRequired(),
                request.consentMarketing(),
                utm.source(),
                utm.medium(),
                utm.campaign(),
                request.referrer(),
                ClientHash.device(http),
                ipHash,
                request.q3Wtp()
        );

        repository.save(response);
        log.info("설문 저장 variant={} responseId={}", response.variant(), response.responseId());
        return new ResponseCreateResult(response.responseId(), response.createdAt());
    }
}
