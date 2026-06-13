package com.yupi.yupicturebackend.manager.auth;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.manager.auth.model.SpaceUserPermissionConstant;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Space;
import com.yupi.yupicturebackend.model.entity.SpaceUser;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.enums.SpaceRoleEnum;
import com.yupi.yupicturebackend.model.enums.SpaceTypeEnum;
import com.yupi.yupicturebackend.service.PictureService;
import com.yupi.yupicturebackend.service.SpaceService;
import com.yupi.yupicturebackend.service.SpaceUserService;
import com.yupi.yupicturebackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 自定义权限加载接口实现类
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    /**
     * 默认是 /api
     * 注意：这里原来写的是 server.servelet.context-path，是拼错的
     */
    @Value("${server.servlet.context-path:/api}")
    private String contextPath;

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private PictureService pictureService;

    /**
     * 返回一个账号所拥有的权限码集合
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // 判断 loginType，仅对类型为 "space" 进行权限校验
        if (!StpKit.SPACE_TYPE.equals(loginType)) {
            return new ArrayList<>();
        }
        // 管理员权限，表示权限校验通过
        List<String> ADMIN_PERMISSIONS = spaceUserAuthManager.getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        // 获取上下文对象
        SpaceUserAuthContext authContext = getAuthContextByRequest();
        User loginUser;
        try {
            loginUser = userService.getById(Long.valueOf(loginId.toString()));
        } catch (RuntimeException e) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "Invalid login user");
        }
        // 获取 userId
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "用户未登录");
        }
        Long userId = loginUser.getId();
        if (userService.isAdmin(loginUser)) {
            return ADMIN_PERMISSIONS;
        }
        if (isPublicPictureUploadRequest(authContext)) {
            return Collections.singletonList(SpaceUserPermissionConstant.PICTURE_UPLOAD);
        }
        // 如果有 spaceUserId，必然是团队空间，通过数据库查询 SpaceUser 对象
        Long spaceUserId = authContext.getSpaceUserId();
        SpaceUser spaceUser;
        if (spaceUserId != null) {
            spaceUser = spaceUserService.getById(spaceUserId);
            if (spaceUser == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到空间用户信息");
            }
            // 取出当前登录用户对应的 spaceUser
            SpaceUser loginSpaceUser = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, spaceUser.getSpaceId())
                    .eq(SpaceUser::getUserId, userId)
                    .one();
            if (loginSpaceUser == null) {
                return new ArrayList<>();
            }
            return spaceUserAuthManager.getPermissionsByRole(loginSpaceUser.getSpaceRole());
        }
        // 如果没有 spaceUserId，尝试通过 spaceId 或 pictureId 获取 Space 对象并处理
        Long spaceId = authContext.getSpaceId();
        if (spaceId == null) {
            // 如果没有 spaceId，通过 pictureId 获取 Picture 对象和 Space 对象
            Long pictureId = authContext.getPictureId();
            // 无法确定受保护资源时默认拒绝
            if (pictureId == null) {
                return new ArrayList<>();
            }
            Picture picture = pictureService.lambdaQuery()
                    .eq(Picture::getId, pictureId)
                    .select(Picture::getId, Picture::getSpaceId, Picture::getUserId)
                    .one();
            if (picture == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到图片信息");
            }
            spaceId = picture.getSpaceId();
            // 公共图库，仅本人或管理员可操作
            if (spaceId == null) {
                if (Objects.equals(picture.getUserId(), userId)) {
                    return ADMIN_PERMISSIONS;
                } else {
                    // 不是自己的图片，仅可查看
                    return Collections.singletonList(SpaceUserPermissionConstant.PICTURE_VIEW);
                }
            }
        }
        // 获取 Space 对象
        Space space = spaceService.getById(spaceId);
        if (space == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到空间信息");
        }
        if (Objects.equals(space.getUserId(), userId)) {
            return ADMIN_PERMISSIONS;
        }
        SpaceTypeEnum spaceType = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
        if (spaceType != SpaceTypeEnum.TEAM) {
            return new ArrayList<>();
        }
        // 团队空间，查询 SpaceUser 并获取角色和权限
        spaceUser = spaceUserService.lambdaQuery()
                .eq(SpaceUser::getSpaceId, spaceId)
                .eq(SpaceUser::getUserId, userId)
                .one();
        if (spaceUser == null) {
            return new ArrayList<>();
        }
        return spaceUserAuthManager.getPermissionsByRole(spaceUser.getSpaceRole());
    }


    /**
     * 返回一个账号所拥有的角色标识集合，本项目不使用
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return new ArrayList<>();
    }

    /**
     * 从请求中获取上下文对象
     */
    private SpaceUserAuthContext getAuthContextByRequest() {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

        String contentType = request.getHeader(Header.CONTENT_TYPE.getValue());

        SpaceUserAuthContext authRequest;

        // 兼容 JSON 请求和普通 GET / 表单请求
        if (contentType != null
                && contentType.toLowerCase(Locale.ROOT).startsWith(ContentType.JSON.getValue())) {
            String body = readRequestBody(request);
            if (StrUtil.isBlank(body)) {
                authRequest = new SpaceUserAuthContext();
            } else {
                authRequest = JSONUtil.toBean(body, SpaceUserAuthContext.class);
            }
        } else {
            Map<String, Object> paramMap = getRequestParamMap(request);
            authRequest = BeanUtil.toBean(paramMap, SpaceUserAuthContext.class);
        }

        String requestUri = request.getRequestURI();
        String partUri = requestUri;
        if (StrUtil.isNotBlank(contextPath) && requestUri.startsWith(contextPath + "/")) {
            partUri = requestUri.substring(contextPath.length() + 1);
        } else if (partUri.startsWith("/")) {
            partUri = partUri.substring(1);
        }

        Long id = authRequest.getId();
        switch (partUri) {
            case "picture/upload", "picture/upload/url" -> {
                authRequest.setPictureId(id);
                authRequest.setSpaceUserId(null);
                if (id != null) {
                    authRequest.setSpaceId(null);
                }
            }
            case "picture/delete", "picture/edit" -> {
                authRequest.setPictureId(id);
                authRequest.setSpaceId(null);
                authRequest.setSpaceUserId(null);
            }
            case "picture/get/vo" -> {
                authRequest.setId(null);
                authRequest.setPictureId(id);
                authRequest.setSpaceId(null);
                authRequest.setSpaceUserId(null);
            }
            case "picture/list/page/vo" -> {
                authRequest.setId(null);
                authRequest.setPictureId(null);
                authRequest.setSpaceUserId(null);
            }
            case "picture/search/color", "picture/edit/batch" -> {
                authRequest.setPictureId(null);
                authRequest.setSpaceUserId(null);
            }
            case "picture/out_painting/create_task" -> {
                authRequest.setId(null);
                authRequest.setSpaceId(null);
                authRequest.setSpaceUserId(null);
            }
            case "spaceUser/add", "spaceUser/get", "spaceUser/list" -> {
                authRequest.setId(null);
                authRequest.setPictureId(null);
                authRequest.setSpaceUserId(null);
            }
            case "spaceUser/delete", "spaceUser/edit" -> {
                authRequest.setSpaceUserId(id);
                authRequest.setPictureId(null);
                authRequest.setSpaceId(null);
            }
            default -> {
                authRequest.setPictureId(null);
                authRequest.setSpaceId(null);
                authRequest.setSpaceUserId(null);
            }
        }

        return authRequest;
    }

    /**
     * 读取请求体
     */
    private String readRequestBody(HttpServletRequest request) {
        try {
            return request.getReader()
                    .lines()
                    .collect(Collectors.joining(System.lineSeparator()));
        } catch (IOException e) {
            throw new RuntimeException("读取请求体失败", e);
        }
    }

    /**
     * 获取请求参数 Map
     */
    private Map<String, Object> getRequestParamMap(HttpServletRequest request) {
        Map<String, Object> paramMap = new HashMap<>();

        request.getParameterMap().forEach((key, values) -> {
            if (values != null && values.length > 0) {
                paramMap.put(key, values[0]);
            }
        });

        return paramMap;
    }

    private boolean isPublicPictureUploadRequest(SpaceUserAuthContext authContext) {
        if (authContext.getId() != null || authContext.getPictureId() != null
                || authContext.getSpaceId() != null || authContext.getSpaceUserId() != null) {
            return false;
        }
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String uri = request.getRequestURI();
        return uri.endsWith("/picture/upload") || uri.endsWith("/picture/upload/url");
    }

}
