package edu.fcu.furniturerecyclingbackend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LineLoginService {
    @Value("${line.channel-id}")
    private String channelId;
    @Value("${line.channel-secret}")
    private String channelSecret;
    @Value("${line.callback-url}")
    private String redirectUri;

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
}

