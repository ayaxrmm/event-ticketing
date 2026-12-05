package com.ticketing.identity.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpTest {
    @Test
    void takesLastForwardedValueAddedByGateway() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.18.0.5");
        request.addHeader("X-Forwarded-For", "6.6.6.6, 203.0.113.7 ");

        assertThat(AuthController.clientIp(request)).isEqualTo("203.0.113.7");
    }

    @Test
    void withoutHeaderUsesRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.168.1.10");

        assertThat(AuthController.clientIp(request)).isEqualTo("192.168.1.10");
    }
}
