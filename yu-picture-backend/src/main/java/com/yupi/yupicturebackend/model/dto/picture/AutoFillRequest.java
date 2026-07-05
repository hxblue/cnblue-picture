package com.yupi.yupicturebackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

@Data
public class AutoFillRequest implements Serializable {
    /** 已成功上传的 picture 雪花 id */
    private Long pictureId;
}
