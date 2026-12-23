ALTER TABLE payment_transactions ADD COLUMN refunded_amount NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (refunded_amount >= 0);
ALTER TABLE payment_transactions DROP CONSTRAINT payment_transactions_status_check;
ALTER TABLE payment_transactions ADD CONSTRAINT payment_transactions_status_check CHECK (status IN ('PENDING','COMPLETED','PARTIALLY_REFUNDED','FAILED','REFUNDED'));
