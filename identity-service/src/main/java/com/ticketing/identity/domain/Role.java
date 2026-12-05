package com.ticketing.identity.domain;

/** The three roles of the system. Written into the JWT "roles" claim. */
public enum Role {
    CUSTOMER, ORGANIZER, ADMIN
}
