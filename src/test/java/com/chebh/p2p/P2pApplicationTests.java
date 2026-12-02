package com.chebh.p2p;

import com.chebh.p2p.infrastructure.persistence.AuditLogRepository;
import com.chebh.p2p.infrastructure.persistence.AppUserRepository;
import com.chebh.p2p.infrastructure.persistence.GoodsReceiptRepository;
import com.chebh.p2p.infrastructure.persistence.InvoiceRepository;
import com.chebh.p2p.infrastructure.persistence.InvoiceJpaEntity;
import com.chebh.p2p.infrastructure.persistence.PurchaseOrderRepository;
import com.chebh.p2p.infrastructure.persistence.RequisitionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class P2pApplicationTests {

	private static final String SECRET = "test-only-signing-key-with-at-least-32-bytes";
	private static final String ISSUER = "procure-to-pay-api-test";
	private static final String CREATE_BODY = """
			{
			  "description": "Workstation equipment",
			  "lines": [
			    {
			      "description": "Monitor",
			      "quantity": 2,
			      "unitPrice": 125.50,
			      "currency": "USD"
			    }
			  ]
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AuditLogRepository auditLogs;

	@Autowired
	private RequisitionRepository requisitions;

	@Autowired
	private PurchaseOrderRepository purchaseOrders;

	@Autowired
	private GoodsReceiptRepository goodsReceipts;

	@Autowired
	private InvoiceRepository invoices;

	@Autowired
	private AppUserRepository users;

	@BeforeEach
	void clearDatabase() {
		invoices.deleteAll();
		goodsReceipts.deleteAll();
		purchaseOrders.deleteAll();
		auditLogs.deleteAll();
		requisitions.deleteAll();
		users.deleteAll();
	}

	@Test
	void rejectsRequestsWithoutBearerAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/requisitions"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error", is("unauthorized")));

		mockMvc.perform(get("/api/v1/requisitions")
						.header("Authorization", "Bearer invalid-token"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error", is("unauthorized")));

		mockMvc.perform(get("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "ROOT")))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/requisitions")
						.header("Authorization", bearerForAudience("alice", "another-api", "REQUESTER")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void requesterCanCreateAndSubmitThenApproverCanDecide() throws Exception {
		String createResponse = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("DRAFT")))
				.andExpect(jsonPath("$.total").value(251.00))
				.andReturn().getResponse().getContentAsString();
		UUID requisitionId = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

		mockMvc.perform(post("/api/v1/requisitions/{id}/submit", requisitionId)
						.header("Authorization", bearer("alice", "REQUESTER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("SUBMITTED")));

		mockMvc.perform(post("/api/v1/requisitions/{id}/decision", requisitionId)
						.header("Authorization", bearer("alice", "REQUESTER", "APPROVER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"approved\":true}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/requisitions/{id}/decision", requisitionId)
						.header("Authorization", bearer("manager", "APPROVER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"approved\":true,\"comment\":\"Within budget\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("APPROVED")))
				.andExpect(jsonPath("$.decisionComment", is("Within budget")));

		assertEquals(3, auditLogs.count());
	}

	@Test
	void requesterCannotReadAnotherUsersRequisitionAndApproversCan() throws Exception {
		String response = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		UUID requisitionId = UUID.fromString(objectMapper.readTree(response).get("id").asText());

		mockMvc.perform(get("/api/v1/requisitions/{id}", requisitionId)
						.header("Authorization", bearer("bob", "REQUESTER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error", is("forbidden")));

		mockMvc.perform(get("/api/v1/requisitions/{id}", requisitionId)
						.header("Authorization", bearer("manager", "APPROVER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.requesterId", is("alice")));
	}

	@Test
	void requesterCannotMakeAnApprovalDecision() throws Exception {
		mockMvc.perform(post("/api/v1/requisitions/{id}/decision", UUID.randomUUID())
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"approved\":true}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error", is("forbidden")));
	}

	@Test
	void draftEditsRequireOwnershipAndCurrentVersion() throws Exception {
		String response = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		JsonNode created = objectMapper.readTree(response);
		UUID id = UUID.fromString(created.get("id").asText());
		long version = created.get("version").asLong();
		String edit = CREATE_BODY.replace("Workstation equipment", "Updated equipment")
				.replaceFirst("\\{", "{\"version\":" + version + ",");

		mockMvc.perform(put("/api/v1/requisitions/{id}", id)
						.header("Authorization", bearer("bob", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON).content(edit))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/v1/requisitions/{id}", id)
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON).content(edit))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description", is("Updated equipment")))
				.andExpect(jsonPath("$.version").value(version + 1));

		mockMvc.perform(put("/api/v1/requisitions/{id}", id)
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON).content(edit))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error", is("conflict")));
		assertEquals(2, auditLogs.count());

		String submitted = mockMvc.perform(post("/api/v1/requisitions/{id}/submit", id)
						.header("Authorization", bearer("alice", "REQUESTER")))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		long submittedVersion = objectMapper.readTree(submitted).get("version").asLong();
		String submittedEdit = edit.replace("\"version\":" + version, "\"version\":" + submittedVersion);
		mockMvc.perform(put("/api/v1/requisitions/{id}", id)
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON).content(submittedEdit))
				.andExpect(status().isBadRequest());
		assertEquals(3, auditLogs.count());
	}

	@Test
	void buyerFinanceHappyPathSupportsPartialReceiptsAndThreeWayMatch() throws Exception {
		String created = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		UUID requisitionId = UUID.fromString(objectMapper.readTree(created).get("id").asText());
		mockMvc.perform(post("/api/v1/requisitions/{id}/submit", requisitionId)
						.header("Authorization", bearer("alice", "REQUESTER")))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/requisitions/{id}/approve", requisitionId)
						.header("Authorization", bearer("manager", "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("APPROVED")));

		String poResponse = mockMvc.perform(post("/api/v1/purchase-orders")
						.header("Authorization", bearer("buyer", "BUYER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"requisitionId\":\"" + requisitionId + "\",\"supplierName\":\"Acme Supply\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("DRAFT")))
				.andReturn().getResponse().getContentAsString();
		JsonNode po = objectMapper.readTree(poResponse);
		UUID poId = UUID.fromString(po.get("id").asText());
		UUID lineId = UUID.fromString(po.get("lines").get(0).get("id").asText());
		mockMvc.perform(post("/api/v1/purchase-orders/{id}/issue", poId)
						.header("Authorization", bearer("buyer", "BUYER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("ISSUED")));

		mockMvc.perform(post("/api/v1/goods-receipts")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"purchaseOrderId\":\"" + poId
								+ "\",\"lines\":[{\"purchaseOrderLineId\":\"" + lineId + "\",\"quantity\":1}]}"))
				.andExpect(status().isOk());
		String firstInvoice = "{\"purchaseOrderId\":\"" + poId
				+ "\",\"invoiceNumber\":\"INV-1\",\"lines\":[{\"purchaseOrderLineId\":\""
				+ lineId + "\",\"quantity\":1,\"unitPrice\":125.50,\"currency\":\"USD\"}]}";
		String invoiceResponse = mockMvc.perform(post("/api/v1/invoices")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON).content(firstInvoice))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		UUID invoiceId = UUID.fromString(objectMapper.readTree(invoiceResponse).get("id").asText());
		mockMvc.perform(post("/api/v1/invoices/{id}/three-way-match", invoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("MATCHED")));
		mockMvc.perform(post("/api/v1/invoices/{id}/approve-payment", invoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("APPROVED_FOR_PAYMENT")));

		mockMvc.perform(post("/api/v1/goods-receipts")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"purchaseOrderId\":\"" + poId
								+ "\",\"lines\":[{\"purchaseOrderLineId\":\"" + lineId + "\",\"quantity\":1}]}"))
				.andExpect(status().isOk());
		String secondInvoiceResponse = mockMvc.perform(post("/api/v1/invoices")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(firstInvoice.replace("INV-1", "INV-2")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("RECEIVED")))
				.andReturn().getResponse().getContentAsString();
		UUID secondInvoiceId = UUID.fromString(objectMapper.readTree(secondInvoiceResponse).get("id").asText());
		mockMvc.perform(post("/api/v1/invoices/{id}/three-way-match", secondInvoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("MATCHED")));
		mockMvc.perform(post("/api/v1/invoices/{id}/approve-payment", secondInvoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("APPROVED_FOR_PAYMENT")));

		mockMvc.perform(post("/api/v1/invoices")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(firstInvoice.replace("INV-1", "INV-MISMATCH")
								.replace("\"quantity\":1", "\"quantity\":3")
								.replace("\"unitPrice\":125.50", "\"unitPrice\":150.00")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("RECEIVED")));
		InvoiceJpaEntity mismatch = invoices.findByPurchaseOrderIdAndInvoiceNumber(poId, "INV-MISMATCH")
				.orElseThrow();
		mockMvc.perform(post("/api/v1/invoices/{id}/three-way-match", mismatch.getId())
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("QUANTITY_AND_PRICE_MISMATCH")));

		mockMvc.perform(post("/api/v1/purchase-orders/{id}/close", poId)
						.header("Authorization", bearer("buyer", "BUYER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("CLOSED")));
		assertEquals(3, invoices.count());

		mockMvc.perform(get("/api/v1/audit").param("entityType", "PURCHASE_ORDER").param("entityId", poId.toString())
						.header("Authorization", bearer("auditor", "AUDITOR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].entityType", is("PURCHASE_ORDER")));
	}

	@Test
	void registeredRequesterCanLogInAndReceiveAUsableToken() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"requester@example.test\",\"password\":\"safe-test-password-2026\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role", is("REQUESTER")));

		String login = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"requester@example.test\",\"password\":\"safe-test-password-2026\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tokenType", is("Bearer")))
				.andReturn().getResponse().getContentAsString();
		String token = objectMapper.readTree(login).get("accessToken").asText();
		mockMvc.perform(get("/api/v1/requisitions").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"requester@example.test\",\"password\":\"wrong-password-2026\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsInvalidLineDataAndPageSize() throws Exception {
		String invalidLine = CREATE_BODY.replace("\"quantity\": 2", "\"quantity\": 0");
		mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(invalidLine))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error", is("validation_failed")));
		assertEquals(0, auditLogs.count());

		mockMvc.perform(get("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error", is("validation_failed")));
	}

	@Test
	void rejectionRequiresACommentAndLeavesTheRequestSubmittedWhenInvalid() throws Exception {
		String response = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("alice", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		UUID requisitionId = UUID.fromString(objectMapper.readTree(response).get("id").asText());
		mockMvc.perform(post("/api/v1/requisitions/{id}/submit", requisitionId)
				.header("Authorization", bearer("alice", "REQUESTER")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/requisitions/{id}/decision", requisitionId)
						.header("Authorization", bearer("manager", "APPROVER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"approved\":false}"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/v1/requisitions/{id}", requisitionId)
						.header("Authorization", bearer("alice", "REQUESTER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("SUBMITTED")));

		mockMvc.perform(post("/api/v1/requisitions/{id}/decision", requisitionId)
						.header("Authorization", bearer("manager", "APPROVER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"approved\":false,\"comment\":\"Missing business justification\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("REJECTED")));
		assertEquals(3, auditLogs.count());
	}

	private static String bearer(String subject, String... roles) {
		return bearerForAudience(subject, ISSUER, roles);
	}

	private static String bearerForAudience(String subject, String audience, String... roles) {
		SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
		Instant now = Instant.now();
		String token = Jwts.builder()
				.issuer(ISSUER)
				.audience().add(audience).and()
				.subject(subject)
				.claim("roles", List.of(roles))
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusSeconds(600)))
				.signWith(key)
				.compact();
		return "Bearer " + token;
	}
}
