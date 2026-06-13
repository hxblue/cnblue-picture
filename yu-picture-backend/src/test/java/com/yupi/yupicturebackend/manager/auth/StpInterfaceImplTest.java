package com.yupi.yupicturebackend.manager.auth;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.yupi.yupicturebackend.manager.auth.model.SpaceUserPermissionConstant;
import com.yupi.yupicturebackend.model.entity.Space;
import com.yupi.yupicturebackend.model.entity.SpaceUser;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.enums.SpaceRoleEnum;
import com.yupi.yupicturebackend.model.enums.SpaceTypeEnum;
import com.yupi.yupicturebackend.service.SpaceService;
import com.yupi.yupicturebackend.service.SpaceUserService;
import com.yupi.yupicturebackend.service.UserService;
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
import static org.mockito.ArgumentMatchers.any;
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

    @Test
    void pictureListKeepsSpaceIdForTeamPermissionCheck() {
        StpInterfaceImpl stpInterface = new StpInterfaceImpl();
        ReflectionTestUtils.setField(stpInterface, "contextPath", "/api");
        setJsonRequest("/api/picture/list/page/vo", "{\"spaceId\":100,\"id\":300}");

        SpaceUserAuthContext context =
                ReflectionTestUtils.invokeMethod(stpInterface, "getAuthContextByRequest");

        assertEquals(100L, context.getSpaceId());
        assertNull(context.getPictureId());
        assertNull(context.getSpaceUserId());
        assertNull(context.getId());
    }

    @Test
    void pictureDetailTreatsIdAsPictureId() {
        StpInterfaceImpl stpInterface = new StpInterfaceImpl();
        ReflectionTestUtils.setField(stpInterface, "contextPath", "/api");
        setRequestWithParameter("/api/picture/get/vo", "id", "200");

        SpaceUserAuthContext context =
                ReflectionTestUtils.invokeMethod(stpInterface, "getAuthContextByRequest");

        assertEquals(200L, context.getPictureId());
        assertNull(context.getSpaceId());
        assertNull(context.getSpaceUserId());
        assertNull(context.getId());
    }

    @Test
    void teamEditorGetsViewPermissionForPictureList() {
        StpInterfaceImpl stpInterface = createStpInterfaceForRegularUser();
        Space teamSpace = new Space();
        teamSpace.setId(100L);
        teamSpace.setUserId(2L);
        teamSpace.setSpaceType(SpaceTypeEnum.TEAM.getValue());

        SpaceService spaceService = mock(SpaceService.class);
        when(spaceService.getById(100L)).thenReturn(teamSpace);

        SpaceUser editor = new SpaceUser();
        editor.setSpaceId(100L);
        editor.setUserId(1L);
        editor.setSpaceRole(SpaceRoleEnum.EDITOR.getValue());
        SpaceUserService spaceUserService = mock(SpaceUserService.class);
        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<SpaceUser> query = mock(LambdaQueryChainWrapper.class);
        when(spaceUserService.lambdaQuery()).thenReturn(query);
        when(query.eq(any(), any())).thenReturn(query);
        when(query.one()).thenReturn(editor);

        SpaceUserAuthManager authManager =
                (SpaceUserAuthManager) ReflectionTestUtils.getField(stpInterface, "spaceUserAuthManager");
        when(authManager.getPermissionsByRole(SpaceRoleEnum.EDITOR.getValue()))
                .thenReturn(List.of(
                        SpaceUserPermissionConstant.PICTURE_VIEW,
                        SpaceUserPermissionConstant.PICTURE_UPLOAD,
                        SpaceUserPermissionConstant.PICTURE_EDIT,
                        SpaceUserPermissionConstant.PICTURE_DELETE
                ));

        ReflectionTestUtils.setField(stpInterface, "spaceService", spaceService);
        ReflectionTestUtils.setField(stpInterface, "spaceUserService", spaceUserService);
        setJsonRequest("/api/picture/list/page/vo", "{\"spaceId\":100}");

        List<String> permissions = stpInterface.getPermissionList(1L, StpKit.SPACE_TYPE);

        assertTrue(permissions.contains(SpaceUserPermissionConstant.PICTURE_VIEW));
    }

    private StpInterfaceImpl createStpInterfaceForRegularUser() {
        User loginUser = new User();
        loginUser.setId(1L);
        loginUser.setUserRole("user");

        UserService userService = mock(UserService.class);
        when(userService.getById(1L)).thenReturn(loginUser);
        when(userService.isAdmin(loginUser)).thenReturn(false);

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
        ReflectionTestUtils.setField(stpInterface, "userService", userService);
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

    private void setRequestWithParameter(String uri, String name, String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        request.addParameter(name, value);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
