請依照以下規格協助我修正後端 + 前端，使「照片可編輯的名稱」能跨頁面永久保存，並可在案件查詢頁正常顯示。

注意：我已經有資料表 application_item_images，不需要新增欄位，請依照現有欄位 image_name 實作。

========================================================
【現有 application_item_images 資料表】
========================================================
image_id uuid PK
item_id uuid FK → application_items.item_id
image_url varchar NOT NULL
image_name varchar  ← 要存前端編輯後的圖片名稱
created_at timestamptz
updated_at timestamptz

請直接使用 image_name，不要新增 display_name。

========================================================
【整體功能需求】
========================================================

1. 使用者在申請頁（ApplyPage.vue）上傳家具照片後，可以編輯每一張圖片的名稱。
2. 這個名稱（name）要在送出申請後存進 application_item_images.image_name。
3. 在案件查詢（CaseCreatedPage.vue / CaseQueryPage.vue）要顯示使用者輸入的 image_name，而不是圖片原本的檔名。
4. 後端 API 在查詢 application 時要回傳 image_name。
5. 前端 ApplyPage 要把照片的結構改成：{ url, name }，送出 API 時 photos 應為：
   [
   { "url": "xxx", "name": "封面照" },
   { "url": "yyy", "name": "背面照" }
   ]

========================================================
【後端修改需求】
========================================================

1. 新增或修正 Entity：ApplicationItemImage
    - UUID imageId
    - ApplicationItem item (ManyToOne)
    - String imageUrl
    - String imageName ← 對應 image_name
    - createdAt, updatedAt

2. Repository：ApplicationItemImageRepository
    - findByItem_ItemId(UUID itemId)

3. DTO 修改：
    - ApplicationItemImageDto { imageId, imageUrl, imageName }
    - ApplicationItemDto 增加 List<ApplicationItemImageDto> images

4. Service：
    - 在 createApplication():
        - 對每張前端傳來的圖片建立 application_item_images
        - image_url 存 url
        - image_name 存 name

    - 在查詢 application 時：
        - 查出 images
        - 回傳 image_name 給前端

5. Controller：
    - POST /api/applications 要正確接收 photos: [{url, name}]
    - GET /api/applications/{id} 回傳 items[].images[].imageName


補充說明：

原本 application_items 表內的 photos 欄位（或 ApplicationItemDto 裡的 List<String> photos）已經廢棄不用。
我們現在完全改成使用 application_item_images 表，並用 List<ApplicationItemImageDto> images 取代。

請你協助我：

1. 刪除所有與 application_items.photos 或 Dto.photos 有關的欄位、程式碼、轉換邏輯。
2. 所有圖片資料一律以 application_item_images 表為主。
3. ApplicationItemDto、ApplicationItem、ApplicationRequestDto、ApplicationResponseDto 全部只保留 images，不保留 photos。
4. createApplication()、getApplicationById() 完全以 images 為準，不要再處理或讀取 photos。
5. 若有 JSON 欄位映射 photos，要移除。
6. 前端送出 API 時，圖片應該是：photos: [{url, name}] 並在後端轉成 application_item_images。

請確保整個後端都使用新的圖片資料表，並完全移除舊的 photos 字串列表。
