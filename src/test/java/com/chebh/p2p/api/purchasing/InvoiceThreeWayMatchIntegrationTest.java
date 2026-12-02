package com.chebh.p2p.api.purchasing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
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

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:invoice-workflow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvoiceThreeWayMatchIntegrationTest {

	private static final String SECRET = "test-only-signing-key-with-at-least-32-bytes";
	private static final String ISSUER = "procure-to-pay-api-test";
	private static final String CREATE_BODY = """
			{
			  "description": "Invoice matching equipment",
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

	@Test
	void priceMismatchIsPersistedAndVisibleOnlyToAuthorizedFinanceRoles() throws Exception {
		String created = mockMvc.perform(post("/api/v1/requisitions")
						.header("Authorization", bearer("requester", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(CREATE_BODY))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		UUID requisitionId = UUID.fromString(objectMapper.readTree(created).get("id").asText());

		mockMvc.perform(post("/api/v1/requisitions/{id}/submit", requisitionId)
						.header("Authorization", bearer("requester", "REQUESTER")))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/requisitions/{id}/approve", requisitionId)
						.header("Authorization", bearer("manager", "MANAGER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("APPROVED")));

		mockMvc.perform(post("/api/v1/purchase-orders")
						.header("Authorization", bearer("requester", "REQUESTER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"requisitionId\":\"" + requisitionId + "\",\"supplierName\":\"Acme Supply\"}"))
				.andExpect(status().isForbidden());

		String poResponse = mockMvc.perform(post("/api/v1/purchase-orders")
						.header("Authorization", bearer("buyer", "BUYER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"requisitionId\":\"" + requisitionId + "\",\"supplierName\":\"Acme Supply\"}"))
				.andExpect(status().isOk())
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

		String invoiceResponse = mockMvc.perform(post("/api/v1/invoices")
						.header("Authorization", bearer("finance", "FINANCE"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"purchaseOrderId\":\"" + poId
								+ "\",\"invoiceNumber\":\"PRICE-MISMATCH-1\",\"lines\":[{\"purchaseOrderLineId\":\""
								+ lineId + "\",\"quantity\":1,\"unitPrice\":150.00,\"currency\":\"USD\"}]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("RECEIVED")))
				.andReturn().getResponse().getContentAsString();
		UUID invoiceId = UUID.fromString(objectMapper.readTree(invoiceResponse).get("id").asText());

		mockMvc.perform(get("/api/v1/invoices/{id}", invoiceId))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/invoices/{id}/three-way-match", invoiceId)
						.header("Authorization", bearer("buyer", "BUYER")))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/invoices/{id}/three-way-match", invoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("PRICE_MISMATCH")));

		mockMvc.perform(get("/api/v1/invoices/{id}", invoiceId)
						.header("Authorization", bearer("finance", "FINANCE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id", is(invoiceId.toString())))
				.andExpect(jsonPath("$.status", is("PRICE_MISMATCH")));
		mockMvc.perform(get("/api/v1/audit")
						.param("entityType", "INVOICE")
						.param("entityId", invoiceId.toString())
						.header("Authorization", bearer("auditor", "AUDITOR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].entityType", is("INVOICE")));
	}

	private static String bearer(String subject, String... roles) {
		SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
		Instant now = Instant.now();
		String token = Jwts.builder()
				.issuer(ISSUER)
				.audience().add(ISSUER).and()
				.subject(subject)
				.claim("roles", List.of(roles))
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusSeconds(600)))
				.signWith(key)
				.compact();
		return "Bearer " + token;
	}
}
