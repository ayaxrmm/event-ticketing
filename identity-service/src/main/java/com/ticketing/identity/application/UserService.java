package com.ticketing.identity.application;

import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CurrentUser;
import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;
import com.ticketing.identity.persistence.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    /** Ownership rule: a user sees only own profile, ADMIN sees any. */
    @Transactional(readOnly = true)
    public User get(UUID id, CurrentUser currentUser) {
        currentUser.requireOwnerOrAdmin(id);
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Page<User> list(Pageable pageable) {
        return users.findAll(pageable);
    }

    @Transactional
    public User changeRole(UUID id, Role role) {
        User user = users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
        user.changeRole(role);
        return user;
    }
}
