package com.yupi.yupicturebackend.model.dto.tag;

import com.yupi.yupicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TagQueryRequest extends PageRequest {
    private String name;
}
