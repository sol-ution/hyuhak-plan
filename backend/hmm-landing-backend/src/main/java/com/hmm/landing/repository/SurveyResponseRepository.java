package com.hmm.landing.repository;

import com.hmm.landing.domain.SurveyResponse;

/**
 * 저장소 인터페이스. 지금 구현체는 Sheets 하나뿐이지만,
 * 실험이 통해서 MySQL 로 옮길 때 이 인터페이스 덕분에 Service 를 안 건드린다.
 */
public interface SurveyResponseRepository {
    SurveyResponse save(SurveyResponse response);
}
