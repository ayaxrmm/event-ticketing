package com.ticketing.payment.web;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.GlobalExceptionHandler;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CommonSecurityConfig;
import com.ticketing.payment.application.PaymentProcessingService;
import com.ticketing.payment.application.PaymentQueryService;
import com.ticketing.payment.config.SecurityConfig;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.TestPayments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;

import static com.ticketing.payment.domain.TestPayments.CUSTOMER;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Slice test: only the web layer (controller, security, error handler) is started.
 * Services are replaced by mocks.
 */
@WebMvcTest(controllers = PaymentController.class)
@Import({SecurityConfig.class, CommonSecurityConfig.class, GlobalExceptionHandler.class, PaymentWebMapper.class})
@TestPropertySource(properties = "app.jwt.secret=test-only-secret-not-used-anywhere-else-123456")
class PaymentControllerTest {
    @Autowired
    MockMvc mvc;

    @MockBean
    PaymentQueryService queries;
    @MockBean
    PaymentProcessingService processing;

    private static RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject(CUSTOMER.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/payments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerSearchesOwnPayments_200() throws Exception {
        Payment payment = TestPayments.completed();
        when(queries.search(any(), any(), any())).thenReturn(new PageImpl<>(List.of(payment)));

        mvc.perform(get("/api/v1/payments").param("bookingId", payment.getBookingId().toString()).with(as("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].cardLast4").value("4242"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void customerCannotRefund_403() throws Exception {
        mvc.perform(post("/api/v1/payments/{id}/refund", UUID.randomUUID()).with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(processing);
    }

    @Test
    void customerCannotSeeTotals_403() throws Exception {
        mvc.perform(get("/api/v1/payments/totals").with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void foreignPaymentReturns403() throws Exception {
        UUID id = UUID.randomUUID();
        when(queries.get(eq(id), any())).thenThrow(new ForbiddenException("You can see only your own payments"));

        mvc.perform(get("/api/v1/payments/{id}", id).with(as("CUSTOMER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You can see only your own payments"));
    }

    @Test
    void unknownPaymentReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(queries.get(eq(id), any())).thenThrow(NotFoundException.of("Payment", id));

        mvc.perform(get("/api/v1/payments/{id}", id).with(as("CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void invalidUuidReturns400() throws Exception {
        mvc.perform(get("/api/v1/payments/not-a-uuid").with(as("CUSTOMER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminRefundsCompletedPayment_200() throws Exception {
        Payment payment = TestPayments.completed();
        payment.refund("STUB", TestPayments.NOW);
        when(processing.refund(payment.getId())).thenReturn(payment);

        mvc.perform(post("/api/v1/payments/{id}/refund", payment.getId()).with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
    }

    @Test
    void refundOfFailedPaymentReturns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(processing.refund(id)).thenThrow(new BusinessRuleException("Cannot refund payment"));

        mvc.perform(post("/api/v1/payments/{id}/refund", id).with(as("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void attemptsOfOwnPayment_200() throws Exception {
        Payment payment = TestPayments.completed();
        when(queries.getWithAttempts(eq(payment.getId()), any())).thenReturn(payment);

        mvc.perform(get("/api/v1/payments/{id}/attempts", payment.getId()).with(as("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("CHARGE"))
                .andExpect(jsonPath("$[0].outcome").value("SUCCEEDED"));
    }
}
