-- 啟用 UUID 產生函數
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================
-- Coupons
-- ============================
CREATE TABLE coupons (
                         id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         code VARCHAR(64) NOT NULL,
                         type VARCHAR(32) NOT NULL,
                         value NUMERIC(19,2) NOT NULL,
                         min_amount NUMERIC(19,2),
                         valid_from TIMESTAMPTZ,
                         valid_to TIMESTAMPTZ,
                         active BOOLEAN NOT NULL DEFAULT TRUE,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         CONSTRAINT uk_coupons_code UNIQUE (code)
);

-- ============================
-- Products
-- ============================
CREATE TABLE products (
                          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          sku VARCHAR(64) NOT NULL,
                          name VARCHAR(128) NOT NULL,
                          price NUMERIC(19,2) NOT NULL,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ,
                          CONSTRAINT uk_products_sku UNIQUE (sku)
);

-- ============================
-- Product Stock
-- ============================
CREATE TABLE product_stock (
                                product_id UUID PRIMARY KEY,
                                on_hand INT NOT NULL,
                                allocated INT NOT NULL,
                                version INT NOT NULL,
                                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                CONSTRAINT fk_product_stock_product FOREIGN KEY (product_id) REFERENCES products (id)
);

-- ============================
-- Orders
-- ============================
CREATE TABLE orders (
                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        coupon_id UUID,
                        order_status VARCHAR(32) NOT NULL,
                        items_total NUMERIC(19,2) NOT NULL,
                        discount_total NUMERIC(19,2) NOT NULL,
                        grand_total NUMERIC(19,2) NOT NULL,
                        coupon_code VARCHAR(64),
                        status VARCHAR(50),
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        CONSTRAINT fk_orders_coupon FOREIGN KEY (coupon_id) REFERENCES coupons (id)
);

-- ============================
-- Order Items
-- ============================
CREATE TABLE order_items (
                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             order_id UUID NOT NULL,
                             product_id UUID NOT NULL,
                             qty INT NOT NULL,
                             unit_price NUMERIC(19,2) NOT NULL,
                             subtotal NUMERIC(19,2) NOT NULL,
                             CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
                             CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);

-- ============================
-- Payments
-- ============================
CREATE TABLE payments (
                          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          order_id UUID NOT NULL,
                          amount NUMERIC(19,2) NOT NULL,
                          provider VARCHAR(64) NOT NULL,
                          external_ref VARCHAR(128),
                          status VARCHAR(32) NOT NULL,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id)
);
