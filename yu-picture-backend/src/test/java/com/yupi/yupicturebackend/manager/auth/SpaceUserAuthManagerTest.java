package com.yupi.yupicturebackend.manager.auth;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.yupi.yupicturebackend.manager.auth.model.SpaceUserPermissionConstant;
import com.yupi.yupicturebackend.model.entity.Space;
import com.yupi.yupicturebackend.model.entity.SpaceUser;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.enums.SpaceRoleEnum;
import com.yupi.yupicturebackend.model.enums.SpaceTypeEnum;
import com.yupi.yupicturebackend.service.SpaceUserService;
import com.yupi.yupicturebackend.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpaceUserAuthManagerTest {

    @Test
    void adminRoleIncludesSpaceAnalyzePermission() {
        boolean hasAnalyzePermission = SpaceUserAuthManager.SPACE_USER_AUTH_CONFIG.getRoles().stream()
                .filter(role -> SpaceRoleEnum.ADMIN.getValue().equals(role.getKey()))
                .anyMatch(role -> role.getPermissions().contains(SpaceUserPermissionConstant.SPACE_ANALYZE));

        assertTrue(hasAnalyzePermission);
    }

    @Test
    void teamEditorGetsPictureViewPermission() {
        User editor = new User();
        editor.setId(1L);
        editor.setUserRole("user");

        Space teamSpace = new Space();
        teamSpace.setId(100L);
        teamSpace.setUserId(2L);
        teamSpace.setSpaceType(SpaceTypeEnum.TEAM.getValue());

        SpaceUser membership = new SpaceUser();
        membership.setSpaceId(teamSpace.getId());
        membership.setUserId(editor.getId());
        membership.setSpaceRole(SpaceRoleEnum.EDITOR.getValue());

        UserService userService = mock(UserService.class);
        when(userService.isAdmin(editor)).thenReturn(false);

        SpaceUserService spaceUserService = mock(SpaceUserService.class);
        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<SpaceUser> query = mock(LambdaQueryChainWrapper.class);
        when(spaceUserService.lambdaQuery()).thenReturn(query);
        when(query.eq(any(), any())).thenReturn(query);
        when(query.one()).thenReturn(membership);

        SpaceUserAuthManager authManager = new SpaceUserAuthManager();
        ReflectionTestUtils.setField(authManager, "userService", userService);
        ReflectionTestUtils.setField(authManager, "spaceUserService", spaceUserService);

        List<String> permissions = authManager.getPermissionList(teamSpace, editor);

        assertTrue(permissions.contains(SpaceUserPermissionConstant.PICTURE_VIEW));
        assertEquals(
                SpaceUserAuthManager.SPACE_USER_AUTH_CONFIG.getRoles().stream()
                        .filter(role -> SpaceRoleEnum.EDITOR.getValue().equals(role.getKey()))
                        .findFirst()
                        .orElseThrow()
                        .getPermissions(),
                permissions
        );
    }
}
