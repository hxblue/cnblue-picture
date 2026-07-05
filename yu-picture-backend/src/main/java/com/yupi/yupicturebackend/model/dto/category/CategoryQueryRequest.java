package com.yupi.yupicturebackend.model.dto.category;

import com.yupi.yupicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class CategoryQueryRequest extends PageRequest {
    private String name;
}
