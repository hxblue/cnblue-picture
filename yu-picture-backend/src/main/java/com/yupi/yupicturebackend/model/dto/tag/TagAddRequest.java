package com.yupi.yupicturebackend.model.dto.tag;

import lombok.Data;
import java.io.Serializable;

@Data
public class TagAddRequest implements Serializable {
    private String name;
    private String color;
}
