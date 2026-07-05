package com.yupi.yupicturebackend.model.dto.category;

import lombok.Data;
import java.io.Serializable;

@Data
public class CategoryEditRequest implements Serializable {
    private Long id;
    private String name;
    private String color;
}
