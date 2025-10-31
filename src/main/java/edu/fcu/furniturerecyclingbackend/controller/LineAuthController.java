package edu.fcu.furniturerecyclingbackend.controller;

import edu.fcu.furniturerecyclingbackend.model.App_Users;
import edu.fcu.furniturerecyclingbackend.service.AppUsersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.json.JSONObject;

import java.util.*;

@RestController
@RequestMapping("/auth/line")
public class LineAuthController {

    @Value("${line.channel-id}")
    private String channelId;

    @Value("${line.channel-secret}")
    private String channelSecret;

    @Value("${line.redirect-uri}")
    private String redirectUri;

    private final AppUsersService appUsersService;

    @Autowired
    public LineAuthController(AppUsersService appUsersService) {
        this.appUsersService = appUsersService;
    }

    // Step 1: 導向 LINE 登入頁面
    @GetMapping("/login")
    public ResponseEntity<Void> redirectToLineLogin() {
        String lineAuthUrl = "https://access.line.me/oauth2/v2.1/authorize" +
                "?response_type=code" +
                "&client_id=" + channelId +
                "&redirect_uri=" + redirectUri +
                "&scope=profile%20openid%20email" +
                "&state=abc123"; // state 可自訂防止CSRF
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", lineAuthUrl)
                .build();
    }

    // Step 2: LINE 會在使用者授權後，redirect 回這裡，附帶 code
    @GetMapping("/callback")
    public ResponseEntity<String> handleLineCallback(@RequestParam("code") String code) {
        RestTemplate restTemplate = new RestTemplate();

        // 換 Access Token
        String tokenUrl = "https://api.line.me/oauth2/v2.1/token";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String body = "grant_type=authorization_code" +
                "&code=" + code +
                "&redirect_uri=" + redirectUri +
                "&client_id=" + channelId +
                "&client_secret=" + channelSecret;

        HttpEntity<String> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(tokenUrl, HttpMethod.POST, request, String.class);

        JSONObject tokenResponse = new JSONObject(response.getBody());
        String accessToken = tokenResponse.getString("access_token");

        // 用 Access Token 取得使用者資料
        HttpHeaders profileHeader = new HttpHeaders();
        profileHeader.setBearerAuth(accessToken);
        HttpEntity<Void> profileRequest = new HttpEntity<>(profileHeader);

        ResponseEntity<String> profileResponse = restTemplate.exchange(
                "https://api.line.me/v2/profile", HttpMethod.GET, profileRequest, String.class);

        JSONObject profile = new JSONObject(profileResponse.getBody());
        String lineUserId = profile.getString("userId");
        String displayName = profile.getString("displayName");

        // 嘗試從資料庫找使用者
        Optional<App_Users> existingUser = appUsersService.getUserByLineUserId(lineUserId);
        App_Users user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
        } else {
            // 若沒有該 user，則自動註冊一個
            user = new App_Users();
            user.setUserId(UUID.randomUUID());
            user.setFullName(displayName);
            user.setLineUserId(lineUserId);
            user.setPasswordHash(""); // LINE 登入不需要密碼
            appUsersService.createUser(user);
        }

        return ResponseEntity.ok("LINE 登入成功！使用者：" + user.getFullName());
    }
}

