package com.chebh.p2p.api.requisition;

import com.chebh.p2p.application.requisition.RequisitionService;
import com.chebh.p2p.domain.requisition.Requisition;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RequisitionConflictTest {

	@Test
	void concurrentChangeReturnsConflict() throws Exception {
		UUID id = UUID.randomUUID();
		RequisitionService service = new RequisitionService(null, null, Clock.systemUTC()) {
			@Override
			public Requisition submit(UUID requisitionId, String requesterId) {
				throw new OptimisticLockingFailureException("stale");
			}
		};
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new RequisitionController(service))
				.setControllerAdvice(new ApiExceptionHandler())
				.build();

		mvc.perform(post("/api/v1/requisitions/{id}/submit", id)
						.principal(new TestingAuthenticationToken("alice", null, "ROLE_REQUESTER")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error", is("conflict")));
	}
}
