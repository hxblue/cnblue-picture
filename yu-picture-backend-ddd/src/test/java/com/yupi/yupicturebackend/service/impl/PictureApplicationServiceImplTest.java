package com.yupi.yupicturebackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yupi.cnbluepicture.application.service.impl.PictureApplicationServiceImpl;
import com.yupi.cnbluepicture.interfaces.dto.picture.PictureQueryRequest;
import com.yupi.cnbluepicture.domain.picture.entity.Picture;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.interfaces.vo.picture.PictureVO;
import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthManager;
import com.yupi.cnbluepicture.shared.auth.model.SpaceUserPermissionConstant;
import com.yupi.cnbluepicture.application.service.SpaceApplicationService;
import com.yupi.cnbluepicture.application.service.UserApplicationService;
import com.yupi.cnbluepicture.infrastructure.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static com.yupi.yupicturebackend.constant.SpaceConstant.PICTURE_EDIT;
import static com.yupi.cnbluepicture.domain.user.constant.UserConstant.USER_LOGIN_STATE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PictureApplicationServiceImplTest {

    private final PictureApplicationServiceImpl pictureService = new PictureApplicationServiceImpl();

    @Test
    void getQueryWrapperFiltersBySpaceId() {
        PictureQueryRequest request = new PictureQueryRequest();
        request.setSpaceId(123L);

        QueryWrapper<Picture> queryWrapper = pictureService.getQueryWrapper(request);
        String sqlSegment = queryWrapper.getSqlSegment();

        assertTrue(sqlSegment.contains("spaceId"));
        assertFalse(sqlSegment.contains("userId"));
    }

    @Test
    void getQueryWrapperFiltersPublicPicturesByNullSpaceId() {
        PictureQueryRequest request = new PictureQueryRequest();
        request.setNullSpaceId(true);

        QueryWrapper<Picture> queryWrapper = pictureService.getQueryWrapper(request);
        String sqlSegment = queryWrapper.getSqlSegment();

        assertTrue(sqlSegment.contains("spaceId IS NULL"));
        assertFalse(sqlSegment.contains("nullSpaceId"));
    }

    @Test
    void fillPictureWithNameRuleReplacesSequencePlaceholder() {
        Picture firstPicture = new Picture();
        Picture secondPicture = new Picture();

        PictureApplicationServiceImpl.fillPictureWithNameRule(
                List.of(firstPicture, secondPicture),
                "尘blue {序号}"
        );

        assertEquals("尘blue 1", firstPicture.getName());
        assertEquals("尘blue 2", secondPicture.getName());
    }

    @Test
    void sortPicturesByIdListUsesRequestOrder() {
        Picture firstPicture = new Picture();
        firstPicture.setId(100L);
        Picture secondPicture = new Picture();
        secondPicture.setId(200L);

        List<Picture> sortedPictures = PictureApplicationServiceImpl.sortPicturesByIdList(
                List.of(secondPicture, firstPicture),
                List.of(100L, 200L)
        );

        assertEquals(List.of(100L, 200L), sortedPictures.stream().map(Picture::getId).toList());
    }

    @Test
    void getPictureVOReturnsEditPermissionForOwner() {
        long ownerId = 123L;
        Picture picture = new Picture();
        picture.setUserId(ownerId);
        picture.setTags("[]");

        User owner = new User();
        owner.setId(ownerId);

        UserApplicationService userApplicationService = mock(UserApplicationService.class);
        when(userApplicationService.getById(ownerId)).thenReturn(owner);

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(USER_LOGIN_STATE)).thenReturn(owner);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(session);

        ReflectionTestUtils.setField(pictureService, "userService", userApplicationService);

        PictureVO pictureVO = pictureService.getPictureVO(picture, request);

        assertTrue(pictureVO.getPermissionList().contains(PICTURE_EDIT));
    }

    @Test
    void validatePictureForOutPaintingRejectsSmallPicture() {
        Picture picture = new Picture();
        picture.setUrl("https://example.com/small.webp");
        picture.setPicWidth(474);
        picture.setPicHeight(266);
        picture.setPicFormat("webp");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> PictureApplicationServiceImpl.validatePictureForOutPainting(picture)
        );

        assertTrue(exception.getMessage().contains("474×266"));
        assertTrue(exception.getMessage().contains("512~4096"));
    }

    @Test
    void validatePictureForOutPaintingAcceptsSupportedPicture() {
        Picture picture = new Picture();
        picture.setUrl("https://example.com/source.webp");
        picture.setPicWidth(1548);
        picture.setPicHeight(1016);
        picture.setPicFormat("webp");

        PictureApplicationServiceImpl.validatePictureForOutPainting(picture);
    }

    @Test
    void checkPictureAuthAllowsTeamEditorWithEditPermission() {
        User editor = new User();
        editor.setId(200L);
        Space teamSpace = new Space();
        teamSpace.setId(300L);
        teamSpace.setUserId(100L);
        Picture picture = new Picture();
        picture.setSpaceId(teamSpace.getId());

        SpaceApplicationService spaceApplicationService = mock(SpaceApplicationService.class);
        when(spaceApplicationService.getById(teamSpace.getId())).thenReturn(teamSpace);
        SpaceUserAuthManager authManager = mock(SpaceUserAuthManager.class);
        when(authManager.getPermissionList(teamSpace, editor))
                .thenReturn(List.of(SpaceUserPermissionConstant.PICTURE_EDIT));

        ReflectionTestUtils.setField(pictureService, "spaceService", spaceApplicationService);
        ReflectionTestUtils.setField(pictureService, "spaceUserAuthManager", authManager);

        pictureService.checkPictureAuth(editor, picture);
    }
}
