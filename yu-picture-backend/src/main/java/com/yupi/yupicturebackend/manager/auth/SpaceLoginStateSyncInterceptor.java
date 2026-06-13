package com.yupi.yupicturebackend.manager.auth;

import com.yupi.yupicturebackend.model.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Objects;

import static com.yupi.yupicturebackend.constant.UserConstant.USER_LOGIN_STATE;

/**
 * Migrates existing Spring Session logins into the team-space Sa-Token account system.
 */
@Component
public class SpaceLoginStateSyncInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return true;
        }
        Object loginUserObj = session.getAttribute(USER_LOGIN_STATE);
        if (!(loginUserObj instanceof User loginUser) || loginUser.getId() == null) {
            return true;
        }
        Object spaceLoginId = StpKit.SPACE.getLoginIdDefaultNull();
        if (!Objects.equals(String.valueOf(loginUser.getId()), String.valueOf(spaceLoginId))) {
            StpKit.SPACE.login(loginUser.getId());
            StpKit.SPACE.getSession().set(USER_LOGIN_STATE, loginUser);
        }
        return true;
    }
}
