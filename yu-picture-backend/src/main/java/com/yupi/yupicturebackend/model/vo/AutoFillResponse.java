package com.yupi.yupicturebackend.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class AutoFillResponse implements Serializable {
    /** AI 生成的一句话简介（已 trim、截断 800；可能为 null） */
    private String introduction;
    /** 过滤/去重后的合法标签（数量上限 10；可能为空列表） */
    private List<String> tags;
    /** 本轮新建到 tag 字典表的标签名 (⊆ tags) */
    private List<String> createdNewTags;
}
