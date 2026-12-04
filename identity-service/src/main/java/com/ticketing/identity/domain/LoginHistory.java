package com.ticketing.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** One successful login of a user (User 1-* LoginHistory). */
@Entity
@Table(name = "login_history")
public class LoginHistory {
    private static final int USER_AGENT_MAX = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "logged_in_at", nullable = false)
    private Instant loggedInAt;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = USER_AGENT_MAX)
    private String userAgent;

    protected LoginHistory() {
        // for JPA
    }

    public LoginHistory(User user, String ipAddress, String userAgent) {
        this.user = user;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent != null && userAgent.length() > USER_AGENT_MAX
                ? userAgent.substring(0, USER_AGENT_MAX)
                : userAgent;
        this.loggedInAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Instant getLoggedInAt() { return loggedInAt; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
}
