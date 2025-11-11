請幫我改進這個 LINE 登入 callback 控制器的邏輯：

目前程式會在使用者登入 LINE 並同意授權後，直接回傳一個 JSON（包含 lineUserId、displayName、email、pictureUrl）。  
我要改成以下邏輯：

---
【登入流程邏輯】

1️⃣ 使用者從 LINE 登入完成後，LINE 平台會回傳一個 id_token。
我們在後端驗證 id_token、解析出 lineUserId、displayName、email、pictureUrl。

2️⃣ 後端拿 lineUserId 去資料庫（app_users）查：
- 如果找到 → 表示使用者已綁定過 → 直接登入成功。
- 如果沒找到 → 表示新會員 → 需要去填寫基本資料。

3️⃣ 登入成功（舊會員）：
- 產生正式 JWT（例如用 jwtService.generateAccessToken(user)）
- 使用 HTTP 302 redirect 導向前端的 application 頁面，例如：
  https://furniturerecycling-frontend.onrender.com/application?token={jwt}

4️⃣ 首次綁定（新會員）：
- 將 LINE 回傳的基本資料（lineUserId、displayName、email、pictureUrl）包成一顆暫時 token（例如 jwtService.generateTempLineBindToken(profile)）
- 使用 HTTP 302 redirect 導向前端的基本資料填寫頁面：
  https://furniturerecycling-frontend.onrender.com/register?lineToken={tempToken}

---
【實作細節】

- 方法 URL: GET /api/line/callback
- 回傳型別用 ResponseEntity<Void> 並搭配 HttpStatus.FOUND (302)
- 加上 HttpHeaders.LOCATION 設定 redirect 目標
- 如果要組 redirect URL，記得使用 URLEncoder.encode(jwt, StandardCharsets.UTF_8)
- frontendBaseUrl 記得可以用 @Value("${app.frontend-base-url}") 取自設定檔

---
請依照上述邏輯重構 handleLineCallback 方法，確保：
- 舊會員導向 /application?token=JWT
- 新會員導向 /register?lineToken=TEMP_TOKEN
- 不再回傳 JSON 給瀏覽器




請幫我全面檢查並修正 Spring Boot 專案中的 LINE Login callback 實作，
因為目前流程是：

1. /auth/line/login 正常，會導到 LINE 的登入頁面。
2. 使用者在 LINE 頁面按「登入」後，被導回 /auth/line/callback。
3. /auth/line/callback 現在回傳 500，GlobalExceptionHandler 印出 "Unhandled exception caught by GlobalExceptionHandler"。

請你針對以下項目，實際打開並修改程式碼（尤其是 LineAuthController、LineLoginService 或相關類別）：

【1】確認 callback endpoint 正確存在且路徑一致
- 檢查是否有類似：

  @RestController
  @RequestMapping("/auth/line")
  public class LineAuthController {

      private final LineLoginService lineLoginService;

      public LineAuthController(LineLoginService lineLoginService) {
          this.lineLoginService = lineLoginService;
      }

      @GetMapping("/callback")
      public void callback(
              @RequestParam(name = "code", required = false) String code,
              @RequestParam(name = "state", required = false) String state,
              @RequestParam(name = "error", required = false) String error,
              HttpServletResponse response
      ) throws IOException {
          lineLoginService.handleCallback(code, state, error, response);
      }
  }

- 如果目前的路徑不是 `/auth/line/callback` 或參數沒接 `code` / `state` / `error`，請修正為上述形式。
- 確認這個路徑與 application.properties 的 line.callback-url 完全一致：
  line.callback-url=https://furniturerecycling-backend.onrender.com/auth/line/callback

【2】在 LineLoginService 裡實作 handleCallback，並加上完整錯誤 log

請建立或更新：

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

      public void handleCallback(String code, String state, String error, HttpServletResponse response) throws IOException {
          // 1. 處理 LINE 回傳錯誤
          if (error != null) {
              throw new IllegalStateException("LINE Login callback error: " + error);
          }
          if (code == null || code.isBlank()) {
              throw new IllegalStateException("LINE Login callback missing 'code' parameter");
          }

          // 2. 檢查必要設定
          if (channelId == null || channelId.isBlank()) {
              throw new IllegalStateException("LINE Login 設定錯誤：line.channel-id 未設定");
          }
          if (channelSecret == null || channelSecret.isBlank()) {
              throw new IllegalStateException("LINE Login 設定錯誤：line.channel-secret 未設定");
          }
          if (redirectUri == null || redirectUri.isBlank()) {
              throw new IllegalStateException("LINE Login 設定錯誤：line.callback-url 未設定");
          }

          // 3. 呼叫 LINE token API 換取 access_token / id_token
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
                  // 把 LINE 回傳的錯誤 body log 出來，方便在 Render logs 看到原因
                  throw new IllegalStateException("LINE token API 呼叫失敗，狀態碼: "
                          + tokenResponse.getStatusCodeValue()
                          + "，回應內容: " + tokenResponse.getBody());
              }

              // TODO: 這裡解析 tokenResponse.getBody()，取出 id_token / access_token，
              // 驗證 id_token (若有需要)，再建立或登入本系統使用者，發 JWT 或 session。
              // 現在至少不要拋出例外，以便確認 callback 流程正常。

              // 4. 成功後導回前端（目前先導回首頁或固定路徑）
              String redirectTo = frontendBaseUrl + "/line-login-success";
              response.sendRedirect(redirectTo);

          } catch (Exception ex) {
              // 讓 GlobalExceptionHandler 可以看到完整 stack trace
              throw new IllegalStateException("LINE Login callback 流程發生例外", ex);
          }
      }
}

【3】避免 500 卻看不到錯誤原因
- 確認 GlobalExceptionHandler 的 Exception handler 是：

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Object> handleException(Exception ex) {
  log.error("Unhandled exception caught by GlobalExceptionHandler", ex);
  Map<String, Object> body = new HashMap<>();
  body.put("error", "Internal Server Error");
  body.put("message", "伺服器發生錯誤，請稍後再試或聯絡系統管理員");
  return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
  }

- 一定要把 ex 傳進 log.error，這樣我在 Render Logs 中可以直接看到真實錯誤（包含 LINE token API 的回應）。

【4】檢查設定是否與 callback 實作一致

請再幫我確認：

- application.properties 中：
  line.channel-id、line.channel-secret、line.callback-url、line.token-url、line.authorize-url、app.frontend-base-url 都存在且拼字正確。
- callback-url 與 LINE Developers 後台設定的 Callback URL 完全一致。
- handleCallback 使用的 redirectUri 就是 line.callback-url，不要混用其它 key。

【5】最後請列出你修改了哪些檔案與重點變更

完成後請輸出：
- 修改檔案清單
- 每個檔案修改的重點說明（例如：修正 callback 參數、補上 token API 呼叫錯誤處理、補 log 等）
- 確保 /auth/line/login → LINE → /auth/line/callback → redirect 到前端 的流程在程式碼上是閉合且不會再無腦丟 500。

