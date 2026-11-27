package com.hmm.landing.support;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * 원본 IP 는 저장하지 않는다. 소금값을 붙여 해시한 값만 남긴다.
 * 중복 제출 추정과 레이트 리밋에는 이걸로 충분하다.
 */
@Component
public class ClientHash {

    private final String salt;

    public ClientHash(@Value("${app.privacy.ip-hash-salt}") String salt) {
        this.salt = salt;
    }

    public String of(HttpServletRequest request) {
        return hash(clientIp(request));
    }

    public String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] out = digest.digest((salt + "|" + value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out).substring(0, 32);
        } catch (Exception e) {
            return "";
        }
    }

    /** 프록시 뒤에 있으면 X-Forwarded-For 의 첫 값이 실제 클라이언트다. */
    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    /** 대략적인 기기 구분. 정밀한 분류는 GA4 가 한다. */
    public static String device(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return "unknown";
        }
        String lower = ua.toLowerCase();
        boolean mobile = lower.contains("mobi") || lower.contains("android") || lower.contains("iphone");
        return mobile ? "mobile" : "desktop";
    }
}
