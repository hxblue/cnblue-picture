package com.yupi.yupicturebackend.service.impl;

import com.yupi.yupicturebackend.manager.auth.SpaceUserAuthManager;
import com.yupi.yupicturebackend.model.entity.Space;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.SpaceVO;
import com.yupi.yupicturebackend.model.vo.UserVO;
import com.yupi.yupicturebackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.yupi.yupicturebackend.constant.SpaceConstant.PICTURE_UPLOAD;
import static com.yupi.yupicturebackend.constant.SpaceConstant.SPACE_ANALYZE;
import static com.yupi.yupicturebackend.constant.UserConstant.USER_LOGIN_STATE;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpaceServiceImplTest {

    @Test
    void getSpaceVOReturnsOwnerPermissions() {
        long ownerId = 123L;
        Space space = new Space();
        space.setUserId(ownerId);

        User owner = new User();
        owner.setId(ownerId);

        UserService userService = mock(UserService.class);
        when(userService.getById(ownerId)).thenReturn(owner);
        when(userService.getUserVO(owner)).thenReturn(new UserVO());

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(USER_LOGIN_STATE)).thenReturn(owner);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(session);

        SpaceServiceImpl spaceService = new SpaceServiceImpl();
        spaceService.userService = userService;
        SpaceUserAuthManager authManager = mock(SpaceUserAuthManager.class);
        when(authManager.getPermissionList(space, owner))
                .thenReturn(List.of(PICTURE_UPLOAD, SPACE_ANALYZE));
        spaceService.spaceUserAuthManager = authManager;

        SpaceVO spaceVO = spaceService.getSpaceVO(space, request);

        assertTrue(spaceVO.getPermissionList().contains(PICTURE_UPLOAD));
        assertTrue(spaceVO.getPermissionList().contains(SPACE_ANALYZE));
    }
}
