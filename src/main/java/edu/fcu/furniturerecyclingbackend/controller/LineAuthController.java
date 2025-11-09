package edu.fcu.furniturerecyclingbackend.controller;

import edu.fcu.furniturerecyclingbackend.service.LineAuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.lang.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.util.UUID;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LineAuthController
 * 處理 LINE OAuth2 登入流程的 API，包含登入與 callback。
 */
@RestController // 標註為 REST API Controller
@RequestMapping("/api/line") // 所有 API 路徑前綴，符合 prompt.md 規範
@RequiredArgsConstructor // 自動產生建構子注入 lineAuthService
public class LineAuthController {
    // 注入 LINE 登入服務層
    private final LineAuthService lineAuthService;
    private static final Logger logger = LoggerFactory.getLogger(LineAuthController.class);

    @Value("${app.frontend-base-url}")
    private String frontendBaseUrl;

    /**
     * LINE 登入 API
     * 產生 state/nonce 並導向 LINE 授權頁面
     * @param resp 回應物件
     * @param session 使用者 session
     */
    @GetMapping("/login")
    public void login(@NonNull HttpServletResponse resp, @NonNull HttpSession session) throws IOException {
        // 產生隨機 state/nonce 並存入 session
        String state = UUID.randomUUID().toString();
        String nonce = UUID.randomUUID().toString();
        session.setAttribute("LINE_STATE", state);
        session.setAttribute("LINE_NONCE", nonce);
        // 導向 LINE 授權頁面
        resp.sendRedirect(lineAuthService.buildAuthorizeUrl(state, nonce));
    }

    /**
     * LINE callback API
     * 處理 LINE 授權回傳，判斷新舊會員，回傳 profile 或 JWT。
     * @param code LINE 授權回傳 code
     * @param state LINE 授權回傳 state
     * @param session 使用者 session
     * @return ResponseEntity<Void> 302 redirect
     */
    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam String code, @RequestParam String state,
                                         @NonNull HttpSession session) {
        // 驗證 state 防止 CSRF
        if (!state.equals(session.getAttribute("LINE_STATE"))) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        var token = lineAuthService.exchangeCodeForToken(code);
        try {
            var profile = lineAuthService.verifyIdTokenAndExtractProfile(
                    token.idToken(), (String) session.getAttribute("LINE_NONCE"));
            boolean isBound = lineAuthService.isLineUserBound(profile.getLineUserId());
            if (isBound) {
                // 舊會員：產生正式 JWT，導向 application
                String jwt = lineAuthService.loginWithLineUser(profile.getLineUserId());
                String redirectUrl = frontendBaseUrl + "/application?token=" + URLEncoder.encode(jwt, StandardCharsets.UTF_8);
                HttpHeaders headers = new HttpHeaders();
                headers.set(HttpHeaders.LOCATION, redirectUrl);
                return new ResponseEntity<>(headers, HttpStatus.FOUND);
            } else {
                // 新會員：產生暫時 token，導向 register
                String tempToken = lineAuthService.generateTempLineBindToken(profile);
                String redirectUrl = frontendBaseUrl + "/register?lineToken=" + URLEncoder.encode(tempToken, StandardCharsets.UTF_8);
                HttpHeaders headers = new HttpHeaders();
                headers.set(HttpHeaders.LOCATION, redirectUrl);
                return new ResponseEntity<>(headers, HttpStatus.FOUND);
            }
        } catch (Exception e) {
            logger.error("verify id_token failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
