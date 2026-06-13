package com.yupi.yupicturebackend.service.impl;

import com.yupi.cnbluepicture.application.service.impl.UserApplicationServiceImpl;
import com.yupi.cnbluepicture.domain.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserApplicationServiceImplTest {

    private final UserApplicationServiceImpl userService = new UserApplicationServiceImpl();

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
