package com.yupi.cnbluepicture.application.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.cnbluepicture.interfaces.dto.spaceuser.SpaceUserAddRequest;
import com.yupi.cnbluepicture.interfaces.dto.spaceuser.SpaceUserQueryRequest;
import com.yupi.cnbluepicture.domain.space.entity.SpaceUser;
import com.yupi.cnbluepicture.interfaces.vo.space.SpaceUserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * @author LENOVO
 * @description 针对表【space_user(空间用户关联)】的数据库操作Service
 * @createDate 2026-06-10 15:18:40
 */
public interface SpaceUserApplicationService extends IService<SpaceUser> {

    /**
     * 校验空间成员
     *
     * @param spaceUser
     */
    void validSpaceUser(SpaceUser spaceUser, boolean add);


    /**
     * 获取查询对象
     *
     * @param spaceUserQueryRequest
     * @return
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    /**
     * 获取空间成员包装类(单条)
     *
     * @param spaceUser
     * @param request
     * @return
     */
    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);

    /**
     * 获取空间成员包装类(列表)
     *
     * @param spaceUserList
     * @return
     */
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);


    /**
     * 创建空间成员
     *
     * @param spaceUserAddRequest
     * @return
     */
    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);


}
