package com.yupi.yupicturebackend.model.dto.tag;

import lombok.Data;
import java.io.Serializable;

@Data
public class TagEditRequest implements Serializable {
    private Long id;
    private String name;
    private String color;
}
