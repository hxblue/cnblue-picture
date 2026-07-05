package com.yupi.yupicturebackend.model.vo;

import com.yupi.yupicturebackend.model.entity.Tag;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import java.util.Date;

@Data
public class TagVO {
    private Long id;
    private String name;
    private String color;
    private Long useCount;
    private Date createTime;

    public static TagVO toVO(Tag tag) {
        if (tag == null) return null;
        TagVO vo = new TagVO();
        BeanUtils.copyProperties(tag, vo);
        return vo;
    }
}
