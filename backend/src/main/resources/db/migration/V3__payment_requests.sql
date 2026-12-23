CREATE TABLE payment_requests (
  id UUID PRIMARY KEY,
  requester_id UUID NOT NULL REFERENCES customers(id),
  payer_email VARCHAR(254),
  amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
  note VARCHAR(200),
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PAID','CANCELLED')),
  created_at TIMESTAMPTZ NOT NULL,
  paid_at TIMESTAMPTZ
);
CREATE INDEX idx_payment_requests_requester_created ON payment_requests(requester_id,created_at DESC);
CREATE INDEX idx_payment_requests_payer_status ON payment_requests(payer_email,status);
