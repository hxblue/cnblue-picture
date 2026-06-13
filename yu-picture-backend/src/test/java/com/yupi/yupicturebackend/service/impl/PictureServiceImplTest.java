package com.yupi.yupicturebackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yupi.yupicturebackend.model.dto.picture.PictureQueryRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Space;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.PictureVO;
import com.yupi.yupicturebackend.manager.auth.SpaceUserAuthManager;
import com.yupi.yupicturebackend.manager.auth.model.SpaceUserPermissionConstant;
import com.yupi.yupicturebackend.service.SpaceService;
import com.yupi.yupicturebackend.service.UserService;
import com.yupi.yupicturebackend.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static com.yupi.yupicturebackend.constant.SpaceConstant.PICTURE_EDIT;
import static com.yupi.yupicturebackend.constant.UserConstant.USER_LOGIN_STATE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PictureServiceImplTest {

    private final PictureServiceImpl pictureService = new PictureServiceImpl();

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

        PictureServiceImpl.fillPictureWithNameRule(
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

        List<Picture> sortedPictures = PictureServiceImpl.sortPicturesByIdList(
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

        UserService userService = mock(UserService.class);
        when(userService.getById(ownerId)).thenReturn(owner);

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(USER_LOGIN_STATE)).thenReturn(owner);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(session);

        ReflectionTestUtils.setField(pictureService, "userService", userService);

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
                () -> PictureServiceImpl.validatePictureForOutPainting(picture)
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

        PictureServiceImpl.validatePictureForOutPainting(picture);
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

        SpaceService spaceService = mock(SpaceService.class);
        when(spaceService.getById(teamSpace.getId())).thenReturn(teamSpace);
        SpaceUserAuthManager authManager = mock(SpaceUserAuthManager.class);
        when(authManager.getPermissionList(teamSpace, editor))
                .thenReturn(List.of(SpaceUserPermissionConstant.PICTURE_EDIT));

        ReflectionTestUtils.setField(pictureService, "spaceService", spaceService);
        ReflectionTestUtils.setField(pictureService, "spaceUserAuthManager", authManager);

        pictureService.checkPictureAuth(editor, picture);
    }
}
