package com.yupi.yupicturebackend.service.impl;

import com.yupi.yupicturebackend.model.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceImplTest {

    private final UserServiceImpl userService = new UserServiceImpl();

    @Test
    void isAdminOnlyAcceptsAdminRole() {
        User admin = new User();
        admin.setUserRole("admin");
        User regularUser = new User();
        regularUser.setUserRole("user");

        assertTrue(userService.isAdmin(admin));
        assertFalse(userService.isAdmin(regularUser));
        assertFalse(userService.isAdmin(null));
    }
}
