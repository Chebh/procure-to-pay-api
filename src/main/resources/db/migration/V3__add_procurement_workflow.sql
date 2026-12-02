ALTER TABLE audit_logs ADD COLUMN entity_type VARCHAR(40) NOT NULL DEFAULT 'REQUISITION';
ALTER TABLE audit_logs ADD COLUMN entity_id UUID;
ALTER TABLE audit_logs ADD COLUMN old_status VARCHAR(40);
ALTER TABLE audit_logs ADD COLUMN new_status VARCHAR(40);
UPDATE audit_logs SET entity_id = requisition_id WHERE entity_id IS NULL;
ALTER TABLE audit_logs ALTER COLUMN entity_id SET NOT NULL;
ALTER TABLE audit_logs DROP CONSTRAINT chk_audit_logs_action;
ALTER TABLE audit_logs ADD CONSTRAINT chk_audit_logs_action
    CHECK (action IN (
        'CREATED', 'UPDATED', 'SUBMITTED', 'APPROVED', 'REJECTED',
        'PO_CREATED', 'PO_ISSUED', 'GOODS_RECEIVED', 'INVOICE_RECEIVED',
        'INVOICE_MATCHED', 'INVOICE_MISMATCH', 'PAYMENT_APPROVED', 'PO_CLOSED'
    ));
CREATE INDEX idx_audit_logs_entity_time ON audit_logs (entity_type, entity_id, occurred_at);

CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY,
    requisition_id UUID NOT NULL UNIQUE REFERENCES requisitions (id) ON DELETE RESTRICT,
    supplier_name VARCHAR(255) NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('DRAFT', 'ISSUED', 'PARTIALLY_RECEIVED', 'FULLY_RECEIVED', 'CLOSED')),
    version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE purchase_order_lines (
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    line_order INTEGER NOT NULL,
    source_line_id UUID NOT NULL,
    description VARCHAR(500) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(19, 4) NOT NULL CHECK (unit_price >= 0),
    currency VARCHAR(3) NOT NULL,
    PRIMARY KEY (purchase_order_id, line_order),
    UNIQUE (source_line_id)
);

CREATE TABLE goods_receipts (
    id UUID PRIMARY KEY,
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders (id) ON DELETE RESTRICT,
    received_by VARCHAR(255) NOT NULL,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE goods_receipt_lines (
    goods_receipt_id UUID NOT NULL REFERENCES goods_receipts (id) ON DELETE CASCADE,
    line_order INTEGER NOT NULL,
    purchase_order_line_id UUID NOT NULL REFERENCES purchase_order_lines (source_line_id) ON DELETE RESTRICT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (goods_receipt_id, line_order)
);

CREATE TABLE invoices (
    id UUID PRIMARY KEY,
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders (id) ON DELETE RESTRICT,
    invoice_number VARCHAR(100) NOT NULL,
    received_by VARCHAR(255) NOT NULL,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(40) NOT NULL CHECK (status IN (
        'RECEIVED', 'MATCHED', 'QUANTITY_MISMATCH', 'PRICE_MISMATCH',
        'QUANTITY_AND_PRICE_MISMATCH', 'APPROVED_FOR_PAYMENT'
    )),
    match_result VARCHAR(40),
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (purchase_order_id, invoice_number)
);
CREATE TABLE invoice_lines (
    invoice_id UUID NOT NULL REFERENCES invoices (id) ON DELETE CASCADE,
    line_order INTEGER NOT NULL,
    purchase_order_line_id UUID NOT NULL REFERENCES purchase_order_lines (source_line_id) ON DELETE RESTRICT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(19, 4) NOT NULL CHECK (unit_price >= 0),
    currency VARCHAR(3) NOT NULL,
    PRIMARY KEY (invoice_id, line_order)
);
