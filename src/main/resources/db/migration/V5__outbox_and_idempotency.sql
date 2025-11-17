-- Flyway V5: create outbox_event and processed_event tables

CREATE TABLE IF NOT EXISTS outbox_event (
  id VARCHAR(36) PRIMARY KEY,
  aggregate_type VARCHAR(100) NOT NULL,
  aggregate_id VARCHAR(36),
  type VARCHAR(100) NOT NULL,
  payload TEXT NOT NULL,
  status VARCHAR(20) NOT NULL,
  retries INTEGER DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
  sent_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX IF NOT EXISTS idx_outbox_status ON outbox_event(status);

CREATE TABLE IF NOT EXISTS processed_event (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  message_id VARCHAR(100) NOT NULL,
  processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_processed_message UNIQUE (message_id)
);
CREATE INDEX IF NOT EXISTS idx_processed_message_id ON processed_event(message_id);

