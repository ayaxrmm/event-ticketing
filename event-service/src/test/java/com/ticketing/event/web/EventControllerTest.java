package com.ticketing.event.web;

import com.ticketing.common.error.GlobalExceptionHandler;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CommonSecurityConfig;
import com.ticketing.event.application.EventApplicationService;
import com.ticketing.event.config.SecurityConfig;
import com.ticketing.event.domain.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EventController.class, SeatController.class})
@Import({SecurityConfig.class, CommonSecurityConfig.class, GlobalExceptionHandler.class, EventWebMapper.class})
@TestPropertySource(properties = "app.jwt.secret=test-only-secret-not-used-anywhere-else-123456")
class EventControllerTest {
    private static final String VALID_EVENT = """
            {"title":"Concert","category":"CONCERT","venue":"Arena","city":"Almaty",
             "startsAt":"2099-06-01T15:00:00Z","endsAt":"2099-06-01T18:00:00Z"}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    EventApplicationService service;

    private static RequestPostProcessor asRole(String role) {
        return jwt().jwt(j -> j.subject(TestData.ORGANIZER.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/events"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotCreateEvent_403() throws Exception {
        mvc.perform(post("/api/v1/events").with(asRole("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_EVENT))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerCreatesEvent_201WithLocation() throws Exception {
        when(service.create(any(), any())).thenReturn(TestData.draftEvent());

        mvc.perform(post("/api/v1/events").with(asRole("ORGANIZER"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_EVENT))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/events/1"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/events").with(asRole("ORGANIZER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void unknownEventReturns404ProblemDetail() throws Exception {
        when(service.get(eq(42L))).thenThrow(NotFoundException.of("Event", 42L));

        mvc.perform(get("/api/v1/events/42").with(asRole("CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Event with id 42 not found"));
    }

    @Test
    void organizerCancelsEvent_204() throws Exception {
        mvc.perform(delete("/api/v1/events/1").with(asRole("ORGANIZER")))
                .andExpect(status().isNoContent());
    }

    @Test
    void customerCannotAddSeats_403() throws Exception {
        mvc.perform(post("/api/v1/events/1/seats").with(asRole("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"section\":\"VIP\",\"rows\":1,\"seatsPerRow\":2,\"price\":100}"))
                .andExpect(status().isForbidden());
    }
}
