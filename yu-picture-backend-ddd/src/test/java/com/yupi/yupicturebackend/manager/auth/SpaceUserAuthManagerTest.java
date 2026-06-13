package com.yupi.yupicturebackend.manager.auth;

import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthManager;
import com.yupi.cnbluepicture.shared.auth.model.SpaceUserPermissionConstant;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceRoleEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SpaceUserAuthManagerTest {

    @Test
    void adminRoleIncludesSpaceAnalyzePermission() {
        boolean hasAnalyzePermission = SpaceUserAuthManager.SPACE_USER_AUTH_CONFIG.getRoles().stream()
                .filter(role -> SpaceRoleEnum.ADMIN.getValue().equals(role.getKey()))
                .anyMatch(role -> role.getPermissions().contains(SpaceUserPermissionConstant.SPACE_ANALYZE));

        assertTrue(hasAnalyzePermission);
    }
}
