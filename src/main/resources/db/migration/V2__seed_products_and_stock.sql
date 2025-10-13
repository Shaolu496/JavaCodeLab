-- 插入商品
WITH inserted_products AS (
INSERT INTO products (id, sku, name, price, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'SKU-1001', 'iPhone 15 Pro', 38900.00, NOW(), NOW()),
    (gen_random_uuid(), 'SKU-1002', 'MacBook Air M3', 42900.00, NOW(), NOW()),
    (gen_random_uuid(), 'SKU-1003', 'iPad Pro 12.9', 35900.00, NOW(), NOW()),
    (gen_random_uuid(), 'SKU-1004', 'AirPods Pro 2', 7490.00, NOW(), NOW()),
    (gen_random_uuid(), 'SKU-1005', 'Apple Watch Ultra 2', 28900.00, NOW(), NOW())
    RETURNING id, sku
    )
-- 插入對應庫存
INSERT INTO product_stock (product_id, on_hand, allocated, version, updated_at)
SELECT
    id,
    CASE sku
        WHEN 'SKU-1001' THEN 50   -- iPhone
        WHEN 'SKU-1002' THEN 30   -- MacBook
        WHEN 'SKU-1003' THEN 20   -- iPad
        WHEN 'SKU-1004' THEN 100  -- AirPods
        WHEN 'SKU-1005' THEN 10   -- Watch
        END AS on_hand,
    0 AS allocated,
    0 AS version,
    NOW()
FROM inserted_products;
