package com.chebh.p2p.api.requisition.dto;

import jakarta.validation.constraints.Size;

public record DecisionRequest(boolean approved, @Size(max = 500) String comment) {
}
