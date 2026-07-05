package com.yupi.yupicturebackend.model.vo;

import lombok.Data;

import java.util.List;
import com.yupi.yupicturebackend.model.vo.CategoryVO;
import com.yupi.yupicturebackend.model.vo.TagVO;

/**
 * 图片标签分类列表视图
 */
@Data
public class PictureTagCategory {

    /**
     * 标签列表
     */
    private List<String> tagList;

    /**
     * 分类列表
     */
    private List<String> categoryList;

    private List<TagVO> hotTagList;
    private List<CategoryVO> hotCategoryList;
}
