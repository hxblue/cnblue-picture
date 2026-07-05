package com.yupi.yupicturebackend.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@TableName(value = "category")
@Data
public class Category {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String color;
    private Date createTime;
    private Date updateTime;
    private Long useCount;
    @TableLogic
    private Integer isDelete;
}
