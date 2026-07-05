package com.yupi.yupicturebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.model.dto.category.CategoryAddRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryEditRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryQueryRequest;
import com.yupi.yupicturebackend.model.entity.Category;
import com.yupi.yupicturebackend.model.vo.CategoryVO;

import java.util.List;

public interface CategoryService extends IService<Category> {
    boolean addCategory(CategoryAddRequest req);
    boolean editCategory(CategoryEditRequest req);
    boolean deleteCategory(Long id);
    Page<CategoryVO> listCategoryByPage(CategoryQueryRequest req);
    List<CategoryVO> listAllCategories();
    long countByCategoryName(String categoryName);

    /** Refresh every category useCount from the picture.category column. Transactional at ServiceImpl level. */
    void batchRefreshUsageCounts();

    /** Return the top-N categories sorted by use_count DESC, LIMIT applied in SQL. */
    List<CategoryVO> listHotCategories(int topN);
}
