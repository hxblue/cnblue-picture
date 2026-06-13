package com.yupi.yupicturebackend.manager.auth;

import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthContext;
import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthManager;
import com.yupi.cnbluepicture.shared.auth.StpInterfaceImpl;
import com.yupi.cnbluepicture.shared.auth.StpKit;
import com.yupi.cnbluepicture.shared.auth.model.SpaceUserPermissionConstant;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceRoleEnum;
import com.yupi.cnbluepicture.application.service.UserApplicationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StpInterfaceImplTest {

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void missingResourceContextFailsClosed() {
        StpInterfaceImpl stpInterface = createStpInterfaceForRegularUser();
        setJsonRequest("/api/spaceUser/list", "{}");

        List<String> permissions = stpInterface.getPermissionList(1L, StpKit.SPACE_TYPE);

        assertTrue(permissions.isEmpty());
    }

    @Test
    void publicPictureUploadOnlyGetsUploadPermission() {
        StpInterfaceImpl stpInterface = createStpInterfaceForRegularUser();
        setJsonRequest("/api/picture/upload/url", "{\"fileUrl\":\"https://example.com/a.png\"}");

        List<String> permissions = stpInterface.getPermissionList(1L, StpKit.SPACE_TYPE);

        assertEquals(List.of(SpaceUserPermissionConstant.PICTURE_UPLOAD), permissions);
    }

    @Test
    void outPaintingIgnoresInjectedSpaceAndGenericIds() {
        StpInterfaceImpl stpInterface = new StpInterfaceImpl();
        ReflectionTestUtils.setField(stpInterface, "contextPath", "/api");
        setJsonRequest("/api/picture/out_painting/create_task",
                "{\"pictureId\":200,\"spaceId\":100,\"id\":300}");

        SpaceUserAuthContext context =
                ReflectionTestUtils.invokeMethod(stpInterface, "getAuthContextByRequest");

        assertEquals(200L, context.getPictureId());
        assertNull(context.getSpaceId());
        assertNull(context.getSpaceUserId());
        assertNull(context.getId());
    }

    @Test
    void spaceUserListIgnoresInjectedMemberId() {
        StpInterfaceImpl stpInterface = new StpInterfaceImpl();
        ReflectionTestUtils.setField(stpInterface, "contextPath", "/api");
        setJsonRequest("/api/spaceUser/list", "{\"spaceId\":100,\"id\":300}");

        SpaceUserAuthContext context =
                ReflectionTestUtils.invokeMethod(stpInterface, "getAuthContextByRequest");

        assertEquals(100L, context.getSpaceId());
        assertNull(context.getSpaceUserId());
        assertNull(context.getPictureId());
        assertNull(context.getId());
    }

    private StpInterfaceImpl createStpInterfaceForRegularUser() {
        User loginUser = new User();
        loginUser.setId(1L);
        loginUser.setUserRole("user");

        UserApplicationService userApplicationService = mock(UserApplicationService.class);
        when(userApplicationService.getById(1L)).thenReturn(loginUser);
        when(userApplicationService.isAdmin(loginUser)).thenReturn(false);

        SpaceUserAuthManager authManager = mock(SpaceUserAuthManager.class);
        when(authManager.getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue()))
                .thenReturn(List.of(
                        SpaceUserPermissionConstant.SPACE_USER_MANAGE,
                        SpaceUserPermissionConstant.PICTURE_UPLOAD,
                        SpaceUserPermissionConstant.PICTURE_EDIT,
                        SpaceUserPermissionConstant.PICTURE_DELETE
                ));

        StpInterfaceImpl stpInterface = new StpInterfaceImpl();
        ReflectionTestUtils.setField(stpInterface, "contextPath", "/api");
        ReflectionTestUtils.setField(stpInterface, "userService", userApplicationService);
        ReflectionTestUtils.setField(stpInterface, "spaceUserAuthManager", authManager);
        return stpInterface;
    }

    private void setJsonRequest(String uri, String body) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        request.setContentType("application/json;charset=UTF-8");
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
