package com.yupi.cnbluepicture.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.cnbluepicture.application.service.SpaceApplicationService;
import com.yupi.cnbluepicture.application.service.SpaceUserApplicationService;
import com.yupi.cnbluepicture.application.service.UserApplicationService;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import com.yupi.cnbluepicture.domain.space.entity.SpaceUser;
import com.yupi.cnbluepicture.domain.space.service.SpaceDomainService;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceLevelEnum;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceRoleEnum;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceTypeEnum;
import com.yupi.cnbluepicture.domain.user.entity.User;
import com.yupi.cnbluepicture.infrastructure.exception.BusinessException;
import com.yupi.cnbluepicture.infrastructure.exception.ErrorCode;
import com.yupi.cnbluepicture.infrastructure.exception.ThrowUtils;
import com.yupi.cnbluepicture.infrastructure.mapper.SpaceMapper;
import com.yupi.cnbluepicture.interfaces.dto.space.SpaceAddRequest;
import com.yupi.cnbluepicture.interfaces.dto.space.SpaceQueryRequest;
import com.yupi.cnbluepicture.interfaces.vo.space.SpaceVO;
import com.yupi.cnbluepicture.interfaces.vo.user.UserVO;
import com.yupi.cnbluepicture.shared.auth.SpaceUserAuthManager;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.yupi.cnbluepicture.domain.user.constant.UserConstant.USER_LOGIN_STATE;

/**
 * @author LENOVO
 * @description 针对表【space(空间)】的数据库操作Service实现
 * @createDate 2026-06-05 18:40:31
 */
@Service
public class SpaceApplicationServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceApplicationService {

    @Resource
    UserApplicationService userApplicationService;

    @Resource
    SpaceUserApplicationService spaceUserApplicationService;

    @Resource
    SpaceUserAuthManager spaceUserAuthManager;
    @Resource
    private SpaceDomainService spaceDomainService;

    // 可选，未为了方便部署
//    @Resource
//    @Lazy
//    private DynamicShardingManager dynamicShardingManager;



    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        return spaceDomainService.getQueryWrapper(spaceQueryRequest);
    }

    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        // 对象转封装类
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        spaceVO.setPermissionList(getPermissionList(space, request));
        // 关联查询用户信息
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userApplicationService.getUserById(userId);
            UserVO userVO = userApplicationService.getUserVO(user);
            spaceVO.setUser(userVO);
        }
        return spaceVO;
    }

    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        // 对象列表 => 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream().map(SpaceVO::objToVo).collect(Collectors.toList());
        // 1. 关联查询用户信息
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userApplicationService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceVO.setUser(userApplicationService.getUserVO(user));
            spaceVO.setPermissionList(getPermissionList(SpaceVO.voToObj(spaceVO), request));
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    /**
     * Resolve permissions for private and team spaces without forcing anonymous
     * list requests to log in.
     */
    private List<String> getPermissionList(Space space, HttpServletRequest request) {
        if (request == null || space == null) {
            return List.of();
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return List.of();
        }
        Object loginUserObj = session.getAttribute(USER_LOGIN_STATE);
        if (!(loginUserObj instanceof User loginUser)) {
            return List.of();
        }
        return spaceUserAuthManager.getPermissionList(space, loginUser);
    }

    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        spaceDomainService.fillSpaceBySpaceLevel(space);
    }

    /**
     * 创建空间
     *
     * @param spaceAddRequest
     * @param loginUser
     * @return
     */

    @Resource
    private TransactionTemplate transactionTemplate;

    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        // 在此处将实体类和 DTO 进行转换
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        // 默认值
        if (StrUtil.isBlank(space.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }

        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        // 填充数据
        this.fillSpaceBySpaceLevel(space);
        // 数据校验
        space.validSpace( true);
        Long userId = loginUser.getId();
        space.setUserId(userId);
        // 权限校验
        if (SpaceLevelEnum.COMMON.getValue() != space.getSpaceLevel() && !loginUser.isAdmin()) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建指定级别的空间");
        }
        // 针对用户进行加锁 控制同一用户只能创建一个私有空间，以及一个团队空间
        String lock = String.valueOf(userId).intern();
        synchronized (lock) {
            Long newSpaceId = transactionTemplate.execute(status -> {
                boolean exists = this.lambdaQuery().eq(Space::getUserId, userId)
                        .eq(Space::getSpaceType, space.getSpaceType())
                        .exists();
                ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "每个用户每类空间只能创建一个");
                // 写入数据库
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
                // 创建成功后，如果是团队空间，关联新增团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == (space.getSpaceType())) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());

                    result =  spaceUserApplicationService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建团队成员记录失败");

                }
//                // 创建分表 (仅对团队空间生效)
//                dynamicShardingManager.createSpacePictureTable(space);

                // 返回新写入的数据 id
                return space.getId();
            });
            // 返回结果是包装类，可以做一些处理
            return Optional.ofNullable(newSpaceId).orElse(-1L);
        }
    }

    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        spaceDomainService.checkSpaceAuth(loginUser , space);
    }

}




