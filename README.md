# JavaDemo1 – 電商後端示範專案

JavaDemo1 是一套以 Spring Boot 3 建置的電商後端範例，涵蓋商品、庫存、訂單、支付與優惠券等交易核心流程，協助面試者向台灣團隊展示後端設計能力。專案預設使用 PostgreSQL，搭配 Flyway 管理 schema 與種子資料，並提供 Mock 與 Stripe 兩種支付閘道，方便進行情境式 Demo。

## 目錄
- [專案定位](#專案定位)
- [核心功能](#核心功能亮點)
- [架構與技術](#架構與技術堆疊)
- [環境需求](#環境需求)
- [快速開始](#快速開始)
- [常用開發指令](#常用開發指令)
- [情境式 Demo 指南](#情境式-demo-指南)
- [測試策略](#測試策略)
- [資料庫結構摘要](#資料庫結構摘要)
- [常見問答](#常見問答)


## 核心功能
- **商品與庫存管理**：商品 CRUD、庫存保留／釋放與同步更新，減少超賣風險。
- **優惠券生命週期**：支援依代碼、啟用狀態、有效期限查詢，並限制優惠券重複使用。
- **訂單流程與金額計算**：下單時自動扣庫、計價並生成訂單快照，可套用或移除優惠券。
- **支付抽象層**：以策略模式實作 Mock 與 Stripe 支付供應商，統一 webhook callback 介面。
- **一致的錯誤處理**：集中式 `@RestControllerAdvice` 將驗證與商業邏輯例外轉換為一致的 JSON 錯誤格式。
- **觀測性**：整合 Spring Boot Actuator 與結構化日誌，便於監控與除錯。

## 架構與技術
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

## 常見問答
**Q：可以改用其他資料庫嗎？** 只要調整 `application.yaml` 與 Flyway migration，即可改用 MySQL、SQL Server 等。

**Q：如何與前端或行動裝置整合？** Swagger UI 提供 API 規格，可將 JSON schema 分享給前端夥伴，同步開發。

**Q：是否支援容器化？**
可，專案已包含 `Dockerfile` 及 `docker-compose.yml`，並提供一組範例環境變數檔 (`.env` 與 `.env.compose`)，方便在本機以容器方式啟動整個開發環境。

## 容器化與 Docker Compose
下面說明如何使用本專案的容器設定（適合在開發或展示時快速建立完整環境：Postgres、Redis、RabbitMQ、pgAdmin、Stripe CLI 以及可選的 Spring Boot 應用）。

重點檔案
- `docker-compose.yml`：定義了多個服務（`pgsql`、`pgadmin`（dev）、`redis`、`rabbit`、`stripe`（dev）、`app`）。`app` service 使用本專案根目錄的 `Dockerfile` 建置映像。
- `Dockerfile`：multi-stage build，使用 Maven 建置後把 Jar 複製到較精簡的 JRE image，並在容器內以 8081 port 提供服務（與 `application.yaml` 內設定一致）。
- `.env` / `.env.compose`：預設環境變數（例如資料庫帳號、密碼、對外連接埠），用於 `docker compose` 的變數注入。

先決條件
- 安裝 Docker Desktop（Windows）。
- 若使用 `docker compose` v2，請用 `docker compose`（空格）；若是舊版 `docker-compose`，請改用 `docker-compose`（減號）。

快速啟動（建議）
1. 在專案根目錄確認 `.env` 或 `.env.compose` 的內容。
   - `.env`：通常包含完整測試用密碼與 key（可直接使用或視安全性編輯）。
   - `.env.compose`：可作為短期測試或 CI 的範例。你可以複製並改成 `.env`：

   ```cmd
   copy .env.compose .env
   ```

2. 使用 Docker Compose 啟動所有服務（包含 `app`）：

   ```cmd
   docker compose --env-file .env up --build -d
   ```

   - 如果想只啟動開發相關服務（含 pgAdmin、Stripe CLI），在 Compose v2 可搭配 profile：

   ```cmd
   docker compose --env-file .env --profile dev up --build -d
   ```

   - 若只想啟動資料庫與應用程式（快速測試），可指定服務：

   ```cmd
   docker compose --env-file .env up --build -d pgsql app
   ```

常用命令
- 查看服務狀態與日誌：

  ```cmd
  docker compose ps
  docker compose logs -f app
  docker compose logs -f pgsql
  ```

- 停止並移除容器、網路與卷（含資料卷）

  ```cmd
  docker compose down -v
  ```

- 重新建立與強制建置映像：

  ```cmd
  docker compose build --no-cache
  docker compose up --build -d
  ```

重要環境變數（位於 `.env`）
- POSTGRES_VERSION, POSTGRES_USER, POSTGRES_PASSWORD, POSTGRES_DB, POSTGRES_PORT
- APP_PORT（容器內 Spring Boot 為 8081，host 可用此變數映射）
- REDIS_PORT, RABBIT_PORT, RABBIT_UI_PORT、STRIPE_API_KEY、STRIPE_WEBHOOK_SECRET

注意事項與提示
- `app` service 的 `depends_on` 使用健康檢查（healthcheck），會等 PostgreSQL 與 RabbitMQ 場景準備好才啟動應用。首次啟動時，Flyway migration 會在應用啟動過程中執行。
- 若需要在容器內使用 host network 的資源（例如本機 Postgres），請調整 `SPRING_DATASOURCE_URL` 或避免在 Compose 中啟動 `pgsql`。
- Stripe webhook 測試可使用 `stripe` service（Stripe CLI）或外部的 ngrok／Stripe CLI，在 dev profile 下 `stripe` 會將事件 forward 到容器內的 `/stripe/webhook`。
- 本專案 `Dockerfile` 會在 build 階段執行 `mvn package`，建置會花一些時間；若你只想快速跑測試，可先在主機上執行 `./mvnw clean package` 再從 `target/*.jar` 建映像（或使用 `docker compose` 讓容器內 build）。

範例：只用資料庫與應用測試流程（一鍵）

```cmd
copy .env.compose .env
docker compose --env-file .env up --build -d pgsql app
docker compose logs -f app
```
