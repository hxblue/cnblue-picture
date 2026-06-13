package com.yupi.yupicturebackend.manager.auth;

import lombok.Data;

/**
 * SpaceUserAuthContext
 * 仅保存从请求中提取出的资源 ID，资源和角色信息必须从数据库加载。
 */
@Data
public class SpaceUserAuthContext {

    /**
     * 临时参数，不同请求对应的 id 可能不同
     */
    private Long id;

    /**
     * 图片 ID
     */
    private Long pictureId;

    /**
     * 空间 ID
     */
    private Long spaceId;

    /**
     * 空间用户 ID
     */
    private Long spaceUserId;

}
