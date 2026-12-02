package com.chebh.p2p.api.auth;

import com.chebh.p2p.infrastructure.persistence.AppUserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"app.security.bootstrap-token=test-bootstrap-token",
		"spring.datasource.url=jdbc:h2:mem:admin-workflow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAccountManagementIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AppUserRepository users;

	@Test
	void bootstrapAdminCreatesManagedAccountsAndRestrictsAdministration() throws Exception {
		mockMvc.perform(post("/api/auth/bootstrap")
						.header("X-Bootstrap-Token", "invalid-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin@example.test\",\"password\":\"admin-test-password-2026\"}"))
				.andExpect(status().isUnauthorized());
		assertEquals(0, users.count());

		mockMvc.perform(post("/api/auth/bootstrap")
						.header("X-Bootstrap-Token", "test-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin@example.test\",\"password\":\"admin-test-password-2026\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role", is("ADMIN")));

		String adminLogin = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin@example.test\",\"password\":\"admin-test-password-2026\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roles[0]", is("ADMIN")))
				.andReturn().getResponse().getContentAsString();
		String adminToken = objectMapper.readTree(adminLogin).get("accessToken").asText();

		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"buyer@example.test\",\"password\":\"buyer-test-password-2026\",\"role\":\"BUYER\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role", is("BUYER")));
		assertEquals(2, users.count());

		String requesterRegistration = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"requester@example.test\",\"password\":\"requester-test-password-2026\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		JsonNode requester = objectMapper.readTree(requesterRegistration);

		mockMvc.perform(get("/api/v1/admin/users"))
				.andExpect(status().isUnauthorized());

		String requesterLogin = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"requester@example.test\",\"password\":\"requester-test-password-2026\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String requesterToken = objectMapper.readTree(requesterLogin).get("accessToken").asText();
		mockMvc.perform(get("/api/v1/admin/users")
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isForbidden());

		String userList = mockMvc.perform(get("/api/v1/admin/users")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()", is(3)))
				.andReturn().getResponse().getContentAsString();
		assertEquals(3, objectMapper.readTree(userList).size());
		assertEquals(requester.get("id").asText(), users.findByUsernameIgnoreCase("requester@example.test")
				.orElseThrow().getId().toString());

		mockMvc.perform(post("/api/auth/bootstrap")
						.header("X-Bootstrap-Token", "test-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"second-admin@example.test\",\"password\":\"second-admin-password-2026\"}"))
				.andExpect(status().isConflict());
	}
}
