package com.yupi.yupicturebackend.model.vo;

import com.yupi.yupicturebackend.model.entity.Category;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import java.util.Date;

@Data
public class CategoryVO {
    private Long id;
    private String name;
    private String color;
    private Long useCount;
    private Date createTime;

    public static CategoryVO toVO(Category category) {
        if (category == null) return null;
        CategoryVO vo = new CategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
