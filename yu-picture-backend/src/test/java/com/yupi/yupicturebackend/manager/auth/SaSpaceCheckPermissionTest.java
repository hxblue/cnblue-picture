package com.yupi.yupicturebackend.manager.auth;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.yupi.yupicturebackend.controller.PictureController;
import com.yupi.yupicturebackend.manager.auth.model.SpaceUserPermissionConstant;
import com.yupi.yupicturebackend.model.dto.picture.PictureEditRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SaSpaceCheckPermissionTest {

    @Test
    void mergedAnnotationContainsRequiredPermission() throws NoSuchMethodException {
        Method method = PictureController.class.getDeclaredMethod(
                "editPicture", PictureEditRequest.class, HttpServletRequest.class);

        SaCheckPermission annotation =
                AnnotatedElementUtils.getMergedAnnotation(method, SaCheckPermission.class);

        assertNotNull(annotation);
        assertEquals(StpKit.SPACE_TYPE, annotation.type());
        assertArrayEquals(new String[]{SpaceUserPermissionConstant.PICTURE_EDIT}, annotation.value());
    }
}
