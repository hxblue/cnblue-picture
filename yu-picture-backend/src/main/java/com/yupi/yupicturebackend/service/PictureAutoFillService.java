package com.yupi.yupicturebackend.service;

import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.model.entity.User;

public interface PictureAutoFillService {
    /**
     * AI 自动填充（admin 触发）。
     *
     * @param request 必传 pictureId
     * @param loginUser 当前登录用户（Controller 传进来；Service 不依赖 SaToken）
     * @return 填充结果体，永远非 null
     * @throws BusinessException NOT_FOUND_ERROR (图片不存在) / FORBIDDEN (无权限) / AI_AUTO_FILL_ERROR (AI 异常)
     */
    AutoFillResponse autoFill(AutoFillRequest request, User loginUser);
}
