package com.yupi.cnbluepicture.interfaces.dto.picture;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureUploadRequest implements Serializable {

    /**
     * 图片 id（用于修改）
     */
    private Long id;

    /**
     * 文件地址
     */
    private String fileUrl;

    /**
     * 图片名称
     */
    private String picName;

    /**
     * 空间ID 之前上传不需要区分不同空间，现在需要了
     */
    private Long spaceId;

    private static final long serialVersionUID = 1L;
}
