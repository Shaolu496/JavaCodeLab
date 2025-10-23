-- Add reserve_request_id to orders for tracking reserve messages
ALTER TABLE IF EXISTS orders
ADD COLUMN IF NOT EXISTS reserve_request_id VARCHAR(128);

