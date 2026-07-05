package com.yupi.yupicturebackend.model.dto.category;

import lombok.Data;
import java.io.Serializable;

@Data
public class CategoryAddRequest implements Serializable {
    private String name;
    private String color;
}
