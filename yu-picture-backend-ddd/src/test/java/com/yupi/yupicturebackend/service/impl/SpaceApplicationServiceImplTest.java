package com.yupi.yupicturebackend.service.impl;

import com.yupi.cnbluepicture.application.service.impl.SpaceApplicationServiceImpl;
import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthManager;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.interfaces.vo.space.SpaceVO;
import com.yupi.cnbluepicture.interfaces.vo.user.UserVO;
import com.yupi.cnbluepicture.application.service.UserApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.yupi.yupicturebackend.constant.SpaceConstant.PICTURE_UPLOAD;
import static com.yupi.yupicturebackend.constant.SpaceConstant.SPACE_ANALYZE;
import static com.yupi.cnbluepicture.domain.user.constant.UserConstant.USER_LOGIN_STATE;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpaceApplicationServiceImplTest {

    @Test
    void getSpaceVOReturnsOwnerPermissions() {
        long ownerId = 123L;
        Space space = new Space();
        space.setUserId(ownerId);

        User owner = new User();
        owner.setId(ownerId);

        UserApplicationService userApplicationService = mock(UserApplicationService.class);
        when(userApplicationService.getById(ownerId)).thenReturn(owner);
        when(userApplicationService.getUserVO(owner)).thenReturn(new UserVO());

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(USER_LOGIN_STATE)).thenReturn(owner);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(session);

        SpaceApplicationServiceImpl spaceService = new SpaceApplicationServiceImpl();
        spaceService.userApplicationService = userApplicationService;
        SpaceUserAuthManager authManager = mock(SpaceUserAuthManager.class);
        when(authManager.getPermissionList(space, owner))
                .thenReturn(List.of(PICTURE_UPLOAD, SPACE_ANALYZE));
        spaceService.spaceUserAuthManager = authManager;

        SpaceVO spaceVO = spaceService.getSpaceVO(space, request);

        assertTrue(spaceVO.getPermissionList().contains(PICTURE_UPLOAD));
        assertTrue(spaceVO.getPermissionList().contains(SPACE_ANALYZE));
    }
}
