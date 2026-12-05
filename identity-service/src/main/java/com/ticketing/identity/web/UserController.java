package com.ticketing.identity.web;

import com.ticketing.common.security.CurrentUser;
import com.ticketing.identity.application.UserService;
import com.ticketing.identity.web.dto.ChangeRoleRequest;
import com.ticketing.identity.web.dto.LoginHistoryResponse;
import com.ticketing.identity.web.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** All endpoints need a valid token. Role rules: @PreAuthorize. Ownership rule: in UserService. */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        CurrentUser current = CurrentUser.from(auth);
        return UserResponse.from(userService.get(current.id(), current));
    }

    /** Only own history: the id comes from the token, never from the request. */
    @GetMapping("/me/logins")
    public Page<LoginHistoryResponse> myLogins(Authentication auth, Pageable pageable) {
        return userService.loginHistory(CurrentUser.from(auth).id(), pageable).map(LoginHistoryResponse::from);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable UUID id, Authentication auth) {
        return UserResponse.from(userService.get(id, CurrentUser.from(auth)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<UserResponse> list(Pageable pageable) {
        return userService.list(pageable).map(UserResponse::from);
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse changeRole(@PathVariable UUID id, @Valid @RequestBody ChangeRoleRequest request) {
        return UserResponse.from(userService.changeRole(id, request.role()));
    }
}
