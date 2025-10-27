# JavaDemo1 – 電商後端示範專案

JavaDemo1 是一套以 Spring Boot 3 建置的電商後端範例，涵蓋商品、庫存、訂單、支付與優惠券等交易核心流程，協助面試者向台灣團隊展示後端設計能力。專案預設使用 PostgreSQL，搭配 Flyway 管理 schema 與種子資料，並提供 Mock 與 Stripe 兩種支付閘道，方便進行情境式 Demo。

## 目錄
- [專案定位](#專案定位)
- [核心功能亮點](#核心功能亮點)
- [架構與技術堆疊](#架構與技術堆疊)
- [環境需求](#環境需求)
- [快速開始](#快速開始)
- [常用開發指令](#常用開發指令)
- [情境式 Demo 指南](#情境式-demo-指南)
- [測試策略](#測試策略)
- [資料庫結構摘要](#資料庫結構摘要)
- [面試分享建議](#面試分享建議)
- [常見問答](#常見問答)

## 專案定位
- **面試展示**：以 RESTful API 展現你對領域建模、交易流程與擴充性設計的掌握。
- **學習範例**：提供清楚的專案結構與註解，適合熟悉 Spring 生態系的工程師快速上手。
- **PoC 雛形**：若團隊需要快速驗證電商概念，也可將此專案作為初始基礎。

## 核心功能亮點
- **商品與庫存管理**：商品 CRUD、庫存保留／釋放與同步更新，減少超賣風險。
- **優惠券生命週期**：支援依代碼、啟用狀態、有效期限查詢，並限制優惠券重複使用。
- **訂單流程與金額計算**：下單時自動扣庫、計價並生成訂單快照，可套用或移除優惠券。
- **支付抽象層**：以策略模式實作 Mock 與 Stripe 支付供應商，統一 webhook callback 介面。
- **一致的錯誤處理**：集中式 `@RestControllerAdvice` 將驗證與商業邏輯例外轉換為一致的 JSON 錯誤格式。
- **觀測性**：整合 Spring Boot Actuator 與結構化日誌，便於監控與除錯。

## 架構與技術堆疊
- **語言／框架**：Java 21、Maven 3.9+、Spring Boot 3.5、Spring MVC、Spring Data JPA、Bean Validation。
- **API 文件**：SpringDoc OpenAPI 產生 Swagger UI，提供可互動的 API 規格。
- **資料庫**：PostgreSQL 14+；Flyway migration 建立 `products`、`product_stocks`、`orders`、`order_items`、`coupons`、`payments` 等核心資料表。
- **支付串接**：Stripe Java SDK 透過環境變數載入金鑰，示範第三方支付整合流程。
- **系統設定**：服務預設執行於 `8081` port，並開啟詳細 Web 與 OpenAPI 日誌，方便排錯。

## 環境需求
1. Java 21（建議 Temurin 或 Oracle 版本）。
2. Maven 3.9 以上版本。
3. PostgreSQL 14+ 資料庫實例。
4. Stripe 測試金鑰（僅在示範 Stripe 閘道時需要）：`STRIPE_SECRET_KEY`、`STRIPE_WEBHOOK_SECRET`。

## 快速開始
1. **取得程式碼與調整設定**
   ```bash
   git clone <repo-url>
   cd JavaDemo1
   ```
   在 `src/main/resources/application.yaml` 調整資料庫連線、帳號與密碼。

2. **建立資料庫**
   ```sql
   CREATE DATABASE mydb;
   ```

3. **啟動應用程式**（會自動執行 Flyway migration）
   ```bash
   ./mvnw spring-boot:run
   ```
   - API 根網址：`http://localhost:8081`
   - Swagger UI：`http://localhost:8081/swagger-ui.html`

4. **載入預設種子資料**
   Migration `V2__seed_products_and_stock.sql` 會匯入五筆蘋果產品與庫存，協助快速驗證流程。

## 常用開發指令
```bash
# 執行單元／整合測試
./mvnw test

# 產生可執行 Jar
./mvnw clean package

# 使用 Spring Boot Devtools 重新啟動
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 格式化程式碼（若專案已設定 Maven formatter 外掛）
./mvnw spotless:apply
```

## 情境式 Demo 指南
以下流程可在面試時快速展示系統設計與 API 行為：

### 1. 建立商品並調整庫存
```bash
curl -X POST http://localhost:8081/api/v1/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"SKU-2001","name":"Magic Keyboard","price":4990}'

curl -X PUT http://localhost:8081/api/v1/products/{productId}/stock \
  -H 'Content-Type: application/json' \
  -d '{"onHand":25}'
```
說明 `ProductController` 與 `StockService` 如何維護庫存，以及樂觀鎖避免併發寫入。

### 2. 建立與查詢優惠券
```bash
curl -X POST http://localhost:8081/api/v1/coupons \
  -H 'Content-Type: application/json' \
  -d '{"code":"WELCOME","type":"AMOUNT","value":200,"active":true}'
```
補充 `/api/v1/coupons?page=0&size=20&code=WEL` 支援分頁與模糊查詢。

### 3. 建立訂單並套用優惠券
```bash
curl -X POST http://localhost:8081/api/v1/orders \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":"<uuid>","qty":2}]}'

curl -X PUT http://localhost:8081/api/v1/orders/{orderId}/apply-coupon \
  -H 'Content-Type: application/json' \
  -d '{"code":"WELCOME"}'
```
解釋 `OrderService` 如何扣庫、驗證優惠券並重新計算訂單金額。

### 4. 呼叫支付流程
```bash
curl -X POST http://localhost:8081/api/v1/payments/mock/{orderId}
```
Mock 閘道會立即回傳支付結果；若啟用 Stripe，會建立 Checkout Session 並透過 `/api/v1/payments/stripe/callback` 接收 webhook。

### 5. 錯誤處理示範
展示輸入不合法資料或重複使用優惠券時的 JSON 錯誤格式，說明 `@RestControllerAdvice` 的統一處理。

## 測試策略
- 使用 `./mvnw test` 執行單元與整合測試，覆蓋 Controller、Service 與 Repository 層。
- `CouponControllerTest`、`OrderServiceTest` 示範 MockMvc 與資料層測試寫法。
- 建議於 CI 中加入 `./mvnw verify`，同步進行測試與靜態檢查。

## 資料庫結構摘要
| 資料表 | 說明 |
| --- | --- |
| `products` | 儲存商品資料，SKU 具唯一性限制。 |
| `product_stocks` | 追蹤庫存數量與樂觀鎖版本欄位。 |
| `coupons` | 儲存優惠券設定、使用次數與有效期限。 |
| `orders` / `order_items` | 訂單主檔與明細，保存結帳金額快照。 |
| `payments` | 記錄支付請求、供應商資訊與狀態流轉。 |

## 面試分享建議
- **架構切角**：先說明六角式分層（Controller／Service／Repository），再補充交易一致性與擴充性考量。
- **挑戰與解法**：著重庫存扣減、優惠券併發控制、支付回呼安全性等主題，展示實務經驗。
- **延伸規劃**：可分享下一步如何導入事件導向、分散式鎖或分帳功能，凸顯系統思維。
- **Demo 流程**：建議先走 Mock 支付流程，再切換 Stripe，對照實際 webhook 回傳。

## 常見問答
**Q：可以改用其他資料庫嗎？** 只要調整 `application.yaml` 與 Flyway migration，即可改用 MySQL、SQL Server 等。

**Q：如何與前端或行動裝置整合？** Swagger UI 提供 API 規格，可將 JSON schema 分享給前端夥伴，同步開發。

**Q：是否支援容器化？** 可自行新增 Dockerfile 與 docker-compose，專案結構已為雲端部署做好模組化拆分準備。

