請依照以下要求修正後端程式碼：

1. 在 ApplicationItem.java 補上照片關聯：
   @OneToMany(mappedBy = "applicationItem", cascade = CascadeType.ALL, orphanRemoval = true)
   private List<ApplicationItemImage> images = new ArrayList<>();

2. 在 ApplicationItemImage.java：
    - 將欄位命名由 item 改為 applicationItem
    - 修正關聯成如下：
      @ManyToOne(fetch = FetchType.LAZY)
      @JoinColumn(name = "item_id")
      private ApplicationItem applicationItem;

3. 修改建立申請流程：
    - 當接收到前端傳來的每一張照片，需建立 ApplicationItemImage 實例
    - 設定 imageUrl 與 imageName
    - 並掛在對應的 ApplicationItem.images 下

4. 修改查詢 API：
    - 回傳的 ApplicationItemDto 需包含 images 陣列，每筆包含 imageUrl 與 imageName

5. 修改 ApplicationItemDto：
    - 移除原 photos 欄位
    - 新增：
      private List<ApplicationItemImageDto> images;

6. 幫我確認整個流程可從資料庫查詢出 image_name 與 image_url，並能在前端案件查詢正常顯示。

請依上述需求自動檢查並修正所有相關後端檔案。
