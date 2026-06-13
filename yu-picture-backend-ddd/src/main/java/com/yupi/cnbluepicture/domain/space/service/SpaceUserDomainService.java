package com.yupi.cnbluepicture.domain.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.cnbluepicture.domain.space.entity.SpaceUser;
import com.yupi.cnbluepicture.interfaces.dto.spaceuser.SpaceUserQueryRequest;

/**
 * @author LENOVO
 * @description 针对表【space_user(空间用户关联)】的数据库操作Service
 * @createDate 2026-06-10 15:18:40
 */
public interface SpaceUserDomainService extends IService<SpaceUser> {



    /**
     * 获取查询对象
     *
     * @param spaceUserQueryRequest
     * @return
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);



}
