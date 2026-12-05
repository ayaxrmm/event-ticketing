package com.ticketing.booking.web;

import com.ticketing.booking.application.BookingService;
import com.ticketing.booking.config.SecurityConfig;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.web.dto.BookingAcceptedResponse;
import com.ticketing.booking.web.dto.BookingItemResponse;

import com.ticketing.common.error.GlobalExceptionHandler;
import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.security.CommonSecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = BookingController.class)
@Import({
        SecurityConfig.class,
        CommonSecurityConfig.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties =
        "app.jwt.secret=test-only-secret-not-used-anywhere-else-123456")
class BookingControllerTest {

    private static final UUID USER_ID =
            UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static final UUID BOOKING_ID = UUID.randomUUID();

    private static final String VALID_BOOKING = """
            {
                "eventId": 1,
                "seatIds": [1, 2],
                "paymentToken": "4242424242424242"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockBean
    private BookingService service;

    private static RequestPostProcessor asRole(String role) {
        return jwt()
                .jwt(j -> j.subject(USER_ID.toString()))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_" + role)
                );
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/bookings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void organizerCannotCreateBookingReturns403() throws Exception {
        mvc.perform(post("/api/v1/bookings")
                        .with(asRole("ORGANIZER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BOOKING))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void customerCanCreateBookingReturns202() throws Exception {
        when(service.create(any(), any(), anyString()))
                .thenReturn(new BookingAcceptedResponse(
                        BOOKING_ID,
                        BookingStatus.PENDING
                ));

        mvc.perform(post("/api/v1/bookings")
                        .with(asRole("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BOOKING))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void customerCannotAccessAllBookingsReturns403() throws Exception {
        mvc.perform(get("/api/v1/bookings/all")
                        .with(asRole("CUSTOMER")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void adminCanAccessAllBookingsReturns200() throws Exception {
        when(service.getAllBookings(
                any(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        mvc.perform(get("/api/v1/bookings/all")
                        .with(asRole("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void customerCanSearchBookingsWithFilters() throws Exception {
        when(service.searchBookings(
                any(),
                eq(BookingStatus.PENDING),
                eq(1L),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mvc.perform(get("/api/v1/bookings")
                        .with(asRole("CUSTOMER"))
                        .param("status", "PENDING")
                        .param("eventId", "1")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(service).searchBookings(
                any(),
                eq(BookingStatus.PENDING),
                eq(1L),
                argThat(p -> p.getPageNumber() == 0
                        && p.getPageSize() == 10)
        );
    }

    @Test
    void ownerCanGetBookingItems() throws Exception {
        when(service.getItems(eq(BOOKING_ID), any()))
                .thenReturn(List.of(
                        new BookingItemResponse(
                                1L, 1L,
                                new BigDecimal("50000.00"))
                ));

        mvc.perform(get("/api/v1/bookings/{id}/items", BOOKING_ID)
                        .with(asRole("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seatId").value(1))
                .andExpect(jsonPath("$[0].price").value(50000));
    }

    @Test
    void anotherUsersBookingReturns403() throws Exception {
        when(service.getById(eq(BOOKING_ID), any()))
                .thenThrow(new ForbiddenException(
                        "You cannot access this booking"));

        mvc.perform(get("/api/v1/bookings/{id}", BOOKING_ID)
                        .with(asRole("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidBookingReturns400() throws Exception {
        mvc.perform(post("/api/v1/bookings")
                        .with(asRole("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 1,
                                    "seatIds": [],
                                    "paymentToken": "4242424242424242"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
