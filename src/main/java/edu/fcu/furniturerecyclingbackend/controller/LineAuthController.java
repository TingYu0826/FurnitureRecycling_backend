package edu.fcu.furniturerecyclingbackend.controller;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import edu.fcu.furniturerecyclingbackend.model.App_Users;
import edu.fcu.furniturerecyclingbackend.service.AppUsersService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.net.URL;
import java.text.ParseException;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/auth/line")
public class LineAuthController {

    @Value("${line.channel-id}")
    private String channelId;

    @Value("${line.token-algorithm}")
    private String tokenAlgorithm;

    @Value("${line.channel-secret}")
    private String channelSecret;

    @Value("${line.redirect-uri}")
    private String redirectUri;

    private final AppUsersService appUsersService;

    @Autowired
    public LineAuthController(AppUsersService appUsersService) {
        this.appUsersService = appUsersService;
    }

    @GetMapping("/login")
    public ResponseEntity<Void> redirectToLineLogin() {
        String lineAuthUrl = "https://access.line.me/oauth2/v2.1/authorize" +
                "?response_type=code" +
                "&client_id=" + channelId +
                "&redirect_uri=" + redirectUri +
                "&scope=profile%20openid%20email" +
                "&state=abc123";
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", lineAuthUrl)
                .build();
    }

    @GetMapping("/callback")
    public ResponseEntity<String> handleLineCallback(@RequestParam("code") String code) throws Exception {
        RestTemplate restTemplate = new RestTemplate();

        // 取得 token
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
        String idToken = tokenResponse.getString("id_token");

        JWTClaimsSet claims = null;

        // 嘗試 RS256
        try {
            claims = verifyWithRS256(idToken);
        } catch (Exception e) {
            System.out.println("RS256 驗證失敗，嘗試 HS256...");
            // RS256 失敗，再嘗試 HS256
            claims = verifyWithHS256(idToken, channelSecret);
        }

        if (claims == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("ID Token 驗證失敗");
        }

        // 取得使用者資訊
        String lineUserId = claims.getSubject();
        String displayName = claims.getStringClaim("name");
        String email = claims.getStringClaim("email");

        Optional<App_Users> existingUser = appUsersService.getUserByLineUserId(lineUserId);
        App_Users user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
        } else {
            user = new App_Users();
            user.setUserId(UUID.randomUUID());
            user.setFullName(displayName);
            user.setLineUserId(lineUserId);
            user.setEmail(email);
            user.setPasswordHash("");
            appUsersService.createUser(user);
        }

        return ResponseEntity.ok("LINE 登入成功！使用者：" + user.getFullName());
    }

    private JWTClaimsSet verifyWithRS256(String idToken) throws Exception {
        SignedJWT signedJWT = SignedJWT.parse(idToken);

        URL jwksUrl = new URL("https://api.line.me/oauth2/v2.1/certs");
        JWKSet publicKeys = JWKSet.load(jwksUrl);
        JWK jwk = publicKeys.getKeyByKeyId(signedJWT.getHeader().getKeyID());
        if (jwk == null) return null;

        RSAKey rsaKey = (RSAKey) jwk;
        RSASSAVerifier verifier = new RSASSAVerifier(rsaKey);

        if (!signedJWT.verify(verifier)) return null;

        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

        if (!claims.getAudience().contains(channelId)) return null;
        if (claims.getExpirationTime().before(new java.util.Date())) return null;

        return claims;
    }

    private JWTClaimsSet verifyWithHS256(String idToken, String secret) throws ParseException, JOSEException {
        SignedJWT signedJWT = SignedJWT.parse(idToken);

        MACVerifier verifier = new MACVerifier(secret);
        if (!signedJWT.verify(verifier)) return null;

        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
        if (!claims.getAudience().contains(channelId)) return null;
        if (claims.getExpirationTime().before(new java.util.Date())) return null;

        return claims;
    }
}


