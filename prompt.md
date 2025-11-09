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
