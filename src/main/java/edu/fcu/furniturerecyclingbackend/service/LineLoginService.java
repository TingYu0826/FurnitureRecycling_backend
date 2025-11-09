package edu.fcu.furniturerecyclingbackend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Service
public class LineLoginService {
    @Value("${line.channel-id}")
    private String channelId;
    @Value("${line.channel-secret}")
    private String channelSecret;
    @Value("${line.callback-url}")
    private String redirectUri;
    @Value("${line.token-url}")
    private String tokenUrl;
    @Value("${line.authorize-url}")
    private String authorizeUrl;
    @Value("${app.frontend-base-url}")
    private String frontendBaseUrl;
    private final RestTemplate restTemplate = new RestTemplate();

    public String buildAuthorizeUrl() {
        if (channelId == null || channelId.isBlank() || redirectUri == null || redirectUri.isBlank()) {
            throw new IllegalStateException("LINE login config is missing: channelId or redirectUri");
        }
        // 組 LINE Login 授權網址
        String base = "https://access.line.me/oauth2/v2.1/authorize";
        String responseType = "code";
        String scope = "openid%20profile%20email";
        String state = java.util.UUID.randomUUID().toString();
        String nonce = java.util.UUID.randomUUID().toString();
        return String.format("%s?response_type=%s&client_id=%s&redirect_uri=%s&scope=%s&state=%s&nonce=%s", base, responseType, channelId, java.net.URLEncoder.encode(redirectUri, java.nio.charset.StandardCharsets.UTF_8), scope, state, nonce);
    }

    public void handleCallback(String code, String state, String error, HttpServletResponse response) throws IOException {
        if (error != null) {
            throw new IllegalStateException("LINE Login callback error: " + error);
        }
        if (code == null || code.isBlank()) {
            throw new IllegalStateException("LINE Login callback missing 'code' parameter");
        }
        if (channelId == null || channelId.isBlank()) {
            throw new IllegalStateException("LINE Login 設定錯誤：line.channel-id 未設定");
        }
        if (channelSecret == null || channelSecret.isBlank()) {
            throw new IllegalStateException("LINE Login 設定錯誤：line.channel-secret 未設定");
        }
        if (redirectUri == null || redirectUri.isBlank()) {
            throw new IllegalStateException("LINE Login 設定錯誤：line.callback-url 未設定");
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("code", code);
            form.add("redirect_uri", redirectUri);
            form.add("client_id", channelId);
            form.add("client_secret", channelSecret);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);
            ResponseEntity<String> tokenResponse = restTemplate.postForEntity(tokenUrl, request, String.class);
            if (!tokenResponse.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("LINE token API 呼叫失敗，狀態碼: "
                        + tokenResponse.getStatusCodeValue()
                        + "，回應內容: " + tokenResponse.getBody());
            }
            // TODO: 解析 tokenResponse.getBody()，驗證 id_token，產生 JWT，依需求導向前端
            String redirectTo = frontendBaseUrl + "/line-login-success";
            response.sendRedirect(redirectTo);
        } catch (Exception ex) {
            throw new IllegalStateException("LINE Login callback 流程發生例外", ex);
        }
    }
}
