package com.hmm.landing.controller;

import com.hmm.landing.dto.ResponseCreateRequest;
import com.hmm.landing.dto.ResponseCreateResult;
import com.hmm.landing.service.SurveyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/responses")
public class ResponseController {

    private final SurveyService surveyService;

    public ResponseController(SurveyService surveyService) {
        this.surveyService = surveyService;
    }

    @PostMapping
    public ResponseEntity<ResponseCreateResult> create(@Valid @RequestBody ResponseCreateRequest request,
                                                       HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(surveyService.submit(request, http));
    }
}
