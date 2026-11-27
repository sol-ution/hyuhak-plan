package com.hmm.landing.sheets;
 
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
 
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
 
/**
 * 서비스 계정 JSON 으로 Sheets API 액세스 토큰을 발급받는다.
 *
 * 외부 구글 클라이언트 라이브러리 없이 JWT 를 직접 서명해서 교환한다.
 * 의존성이 줄고, 라이브러리 버전에 묶이지 않는다.
 * 토큰은 유효기간이 끝나기 5분 전까지 재사용한다.
 *
 * JSON 파싱은 Jackson 3 을 쓴다 — Spring Boot 4 의 기본값이고
 * 패키지가 tools.jackson.* 다. Jackson 2 의 com.fasterxml.jackson.* 와 다르다.
 */
@Component
public class GoogleAccessTokenProvider {
 
    private static final String SCOPE = "https://www.googleapis.com/auth/spreadsheets";
    private static final String DEFAULT_TOKEN_URI = "https://oauth2.googleapis.com/token";
    private static final long LIFETIME_SECONDS = 3600;
    private static final long REFRESH_MARGIN_SECONDS = 300;
 
    private final String clientEmail;
    private final String tokenUri;
    private final PrivateKey privateKey;
 
    private final RestClient restClient = RestClient.create();
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final Base64.Encoder urlEncoder = Base64.getUrlEncoder().withoutPadding();
 
    private volatile String cachedToken;
    private volatile Instant validUntil = Instant.EPOCH;
 
    public GoogleAccessTokenProvider(@Value("${app.sheets.credentials}") String credentials) {
        try {
            String json = looksLikeJson(credentials) ? credentials : Files.readString(Path.of(credentials.trim()));
            JsonNode node = mapper.readTree(json);
 
            this.clientEmail = node.get("client_email").stringValue();
            this.tokenUri = text(node.get("token_uri"), DEFAULT_TOKEN_URI);
            this.privateKey = readPrivateKey(node.get("private_key").stringValue());
        } catch (Exception e) {
            throw new IllegalStateException(
                    "서비스 계정 자격증명을 읽지 못했습니다. GOOGLE_CREDENTIALS 가 JSON 전문이거나 "
                            + "그 파일의 경로인지 확인하세요.", e);
        }
    }
 
    public synchronized String accessToken() {
        if (cachedToken != null && Instant.now().isBefore(validUntil)) {
            return cachedToken;
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
            form.add("assertion", buildSignedAssertion());
 
            String body = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
 
            JsonNode node = mapper.readTree(body);
            cachedToken = node.get("access_token").stringValue();
 
            JsonNode expires = node.get("expires_in");
            long expiresIn = (expires == null || expires.isNull()) ? LIFETIME_SECONDS : expires.longValue();
            validUntil = Instant.now().plusSeconds(Math.max(60, expiresIn - REFRESH_MARGIN_SECONDS));
 
            return cachedToken;
        } catch (Exception e) {
            throw new IllegalStateException("구글 액세스 토큰 발급 실패", e);
        }
    }
 
    private String buildSignedAssertion() throws Exception {
        long now = Instant.now().getEpochSecond();
 
        String header = "{\"alg\":\"RS256\",\"typ\":\"JWT\"}";
        String claims = "{"
                + "\"iss\":\"" + clientEmail + "\","
                + "\"scope\":\"" + SCOPE + "\","
                + "\"aud\":\"" + tokenUri + "\","
                + "\"iat\":" + now + ","
                + "\"exp\":" + (now + LIFETIME_SECONDS)
                + "}";
 
        String signingInput = encode(header) + "." + encode(claims);
 
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(privateKey);
        signer.update(signingInput.getBytes(StandardCharsets.UTF_8));
 
        return signingInput + "." + urlEncoder.encodeToString(signer.sign());
    }
 
    private String encode(String s) {
        return urlEncoder.encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
 
    /** 없거나 null 이면 기본값. */
    private static String text(JsonNode node, String fallback) {
        return (node == null || node.isNull()) ? fallback : node.stringValue();
    }
 
    private static boolean looksLikeJson(String value) {
        return value != null && value.trim().startsWith("{");
    }
 
    private static PrivateKey readPrivateKey(String pem) throws Exception {
        String base64 = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
    }
}