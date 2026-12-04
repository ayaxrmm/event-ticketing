package com.ticketing.identity.web.dto;

import com.ticketing.identity.domain.LoginHistory;

import java.time.Instant;

public record LoginHistoryResponse(Instant loggedInAt, String ipAddress, String userAgent) {
    public static LoginHistoryResponse from(LoginHistory h) {
        return new LoginHistoryResponse(h.getLoggedInAt(), h.getIpAddress(), h.getUserAgent());
    }
}
