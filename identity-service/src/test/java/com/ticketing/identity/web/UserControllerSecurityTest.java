package com.ticketing.identity.web;

import com.ticketing.common.error.GlobalExceptionHandler;
import com.ticketing.common.security.CommonSecurityConfig;
import com.ticketing.identity.application.UserService;
import com.ticketing.identity.config.SecurityConfig;
import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 without token, 403 for wrong role, 200 for the right role. */
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, CommonSecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class UserControllerSecurityTest {
    @Autowired
    MockMvc mvc;

    @MockBean
    UserService userService;

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotListUsers() throws Exception {
        mvc.perform(get("/api/v1/users").with(as("CUSTOMER"))).andExpect(status().isForbidden());
    }

    @Test
    void adminCanListUsers() throws Exception {
        when(userService.list(any())).thenReturn(Page.empty());
        mvc.perform(get("/api/v1/users").with(as("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void customerCannotChangeRoles() throws Exception {
        mvc.perform(put("/api/v1/users/" + UUID.randomUUID() + "/role").with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void meReturnsOwnProfile() throws Exception {
        when(userService.get(any(), any())).thenReturn(new User("a@b.kz", "hash", "A", Role.CUSTOMER));
        mvc.perform(get("/api/v1/users/me").with(as("CUSTOMER"))).andExpect(status().isOk());
    }

    @Test
    void myLoginsNeedsToken() throws Exception {
        mvc.perform(get("/api/v1/users/me/logins")).andExpect(status().isUnauthorized());
    }

    @Test
    void myLoginsReturnsOnlyCallersHistory() throws Exception {
        UUID me = UUID.randomUUID();
        when(userService.loginHistory(any(), any())).thenReturn(Page.empty());

        mvc.perform(get("/api/v1/users/me/logins")
                        .with(jwt().jwt(j -> j.subject(me.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk());

        verify(userService).loginHistory(eq(me), any());
    }

    private static RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
