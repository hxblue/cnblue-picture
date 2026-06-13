package com.yupi.cnbluepicture.infrastructure.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用的请求删除类
 */
@Data
public class DeleteRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    private static final long serialVersionUID = 1L;
}
