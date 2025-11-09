package edu.fcu.furniturerecyclingbackend.controller;

import edu.fcu.furniturerecyclingbackend.service.LineLoginService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.io.IOException;

/**
 * LineAuthController
 * 處理 LINE OAuth2 登入流程的 API，包含登入與 callback。
 */
@RestController // 標註為 REST API Controller
@RequestMapping("/auth/line") // 所有 API 路徑前綴，符合 prompt.md 規範
public class LineAuthController {
    private final LineLoginService lineLoginService;

    public LineAuthController(LineLoginService lineLoginService) {
        this.lineLoginService = lineLoginService;
    }

    /**
     * LINE 登入 API
     * 產生 state/nonce 並導向 LINE 授權頁面
     * @param response 回應物件
     * @throws IOException 異常處理
     */
    @GetMapping("/login")
    public void login(HttpServletResponse response) throws IOException {
        String url = lineLoginService.buildAuthorizeUrl();
        response.sendRedirect(url);
    }
}
