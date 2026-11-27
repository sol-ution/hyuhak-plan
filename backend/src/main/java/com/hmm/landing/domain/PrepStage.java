package com.hmm.landing.domain;

/** Q1 — 현재 취업 준비 상태 (5지선다) */
public enum PrepStage {
    GOAL_ONLY,         // 희망 직무나 진로 목표만 정해져 있다
    ACTIVITIES_KNOWN,  // 필요한 활동은 알지만 순서·일정은 아직 없다
    SCHEDULED,         // 어떤 활동을 언제 할지 정해 두었다
    DETAILED_PLAN,     // 세부 실행 계획까지 정해 두었다
    NO_GOAL            // 아직 희망 직무나 진로 목표를 정하지 못했다
}
