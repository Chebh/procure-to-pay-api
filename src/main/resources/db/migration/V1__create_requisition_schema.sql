CREATE TABLE requisitions (
    id UUID PRIMARY KEY,
    requester_id VARCHAR(255) NOT NULL,
    description VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    decision_comment VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_requisitions_status
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_requisitions_requester_created
    ON requisitions (requester_id, created_at DESC);

CREATE TABLE requisition_lines (
    requisition_id UUID NOT NULL,
    line_order INTEGER NOT NULL,
    description VARCHAR(500) NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    PRIMARY KEY (requisition_id, line_order),
    CONSTRAINT fk_requisition_lines_requisition
        FOREIGN KEY (requisition_id) REFERENCES requisitions (id) ON DELETE CASCADE,
    CONSTRAINT chk_requisition_lines_quantity CHECK (quantity > 0),
    CONSTRAINT chk_requisition_lines_price CHECK (unit_price >= 0)
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    requisition_id UUID NOT NULL,
    actor_id VARCHAR(255) NOT NULL,
    action VARCHAR(20) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    details VARCHAR(1000),
    CONSTRAINT fk_audit_logs_requisition
        FOREIGN KEY (requisition_id) REFERENCES requisitions (id) ON DELETE RESTRICT,
    CONSTRAINT chk_audit_logs_action
        CHECK (action IN ('CREATED', 'SUBMITTED', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_audit_logs_requisition_time
    ON audit_logs (requisition_id, occurred_at);
