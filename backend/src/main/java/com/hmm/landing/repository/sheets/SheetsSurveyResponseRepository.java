package com.hmm.landing.repository.sheets;

import com.hmm.landing.domain.SurveyResponse;
import com.hmm.landing.repository.SurveyResponseRepository;
import com.hmm.landing.sheets.SheetsClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SheetsSurveyResponseRepository implements SurveyResponseRepository {

    private final SheetsClient sheets;
    private final String range;

    public SheetsSurveyResponseRepository(SheetsClient sheets,
                                          @Value("${app.sheets.responses-range}") String range) {
        this.sheets = sheets;
        this.range = range;
    }

    @Override
    public SurveyResponse save(SurveyResponse response) {
        sheets.append(range, List.of(response.toRow()));
        return response;
    }
}
