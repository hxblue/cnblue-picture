package com.yupi.yupicturebackend.manager.websocket.model;

import lombok.Data;

/**
 * Complete client-side cropper state used for collaborative editing.
 */
@Data
public class PictureEditState {

    private Double cropW;

    private Double cropH;

    private Double cropOffsertX;

    private Double cropOffsertY;

    private Double x;

    private Double y;

    private Double scale;

    private Integer rotate;
}
