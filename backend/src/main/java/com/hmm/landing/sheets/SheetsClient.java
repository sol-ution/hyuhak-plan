package com.hmm.landing.sheets;

import com.hmm.landing.exception.SheetsWriteException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Sheets API v4 의 values.append 만 감싼다.
 *
 * update 가 아니라 append 를 쓰는 이유: 행 번호를 직접 계산해서 쓰면
 * 두 명이 동시에 제출할 때 한 명의 데이터가 덮어쓰여진다.
 * append 는 구글 서버가 빈 행을 찾아 붙이므로 그 경합이 없다.
 */
@Component
public class SheetsClient {

    private final GoogleAccessTokenProvider tokens;
    private final String spreadsheetId;
    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://sheets.googleapis.com")
            .build();

    public SheetsClient(GoogleAccessTokenProvider tokens,
                        @Value("${app.sheets.spreadsheet-id}") String spreadsheetId) {
        this.tokens = tokens;
        this.spreadsheetId = spreadsheetId;
    }

    public void append(String range, List<List<Object>> rows) {
        if (rows.isEmpty()) {
            return;
        }
        try {
            restClient.post()
                    .uri(builder -> builder
                            .path("/v4/spreadsheets/{id}/values/{range}:append")
                            .queryParam("valueInputOption", "RAW")
                            .queryParam("insertDataOption", "INSERT_ROWS")
                            .build(spreadsheetId, range))
                    .header("Authorization", "Bearer " + tokens.accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("values", rows))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // 이메일 같은 개인정보가 로그에 남지 않도록 행 내용은 절대 싣지 않는다
            throw new SheetsWriteException("시트 쓰기 실패 range=" + range + " rows=" + rows.size(), e);
        }
    }
}
