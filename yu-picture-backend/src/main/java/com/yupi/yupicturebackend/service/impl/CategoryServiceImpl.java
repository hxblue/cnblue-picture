package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.mapper.CategoryMapper;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.category.CategoryAddRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryEditRequest;
import com.yupi.yupicturebackend.model.dto.category.CategoryQueryRequest;
import com.yupi.yupicturebackend.model.entity.Category;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.vo.CategoryVO;
import com.yupi.yupicturebackend.service.CategoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private static final int HOT_TOP_N = 20;

    @Resource
    private PictureMapper pictureMapper;

    @Override
    public boolean addCategory(CategoryAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Category existing = this.getOne(new QueryWrapper<Category>().eq("name", name));
        ThrowUtils.throwIf(existing != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        Category category = new Category();
        category.setName(name);
        category.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        return this.save(category);
    }

    @Override
    public boolean editCategory(CategoryEditRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Category existing = this.getById(req.getId());
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");
        if (!name.equals(existing.getName())) {
            Category conflict = this.getOne(new QueryWrapper<Category>().eq("name", name));
            ThrowUtils.throwIf(conflict != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        }
        existing.setName(name);
        if (req.getColor() != null) {
            existing.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        }
        return this.updateById(existing);
    }

    @Override
    public boolean deleteCategory(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Category existing = this.getById(id);
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");
        long usage = countByCategoryName(existing.getName());
        ThrowUtils.throwIf(usage > 0, ErrorCode.OPERATION_ERROR,
                "该分类已被 " + usage + " 张图片使用，无法删除");
        return this.removeById(id);
    }

    @Override
    public Page<CategoryVO> listCategoryByPage(CategoryQueryRequest req) {
        long current = req.getCurrent();
        long size = req.getPageSize();
        QueryWrapper<Category> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(req.getName()), "name", req.getName());
        qw.orderBy(StrUtil.isNotEmpty(req.getSortField()),
                "ascend".equals(req.getSortOrder()),
                req.getSortField());
        Page<Category> page = this.page(new Page<>(current, size), qw);
        Page<CategoryVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<CategoryVO> records = page.getRecords().stream().map(CategoryVO::toVO).collect(Collectors.toList());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public List<CategoryVO> listAllCategories() {
        QueryWrapper<Category> qw = new QueryWrapper<>();
        qw.orderByAsc("createTime");
        return this.list(qw).stream().map(CategoryVO::toVO).collect(Collectors.toList());
    }

    @Override
    public long countByCategoryName(String categoryName) {
        if (StrUtil.isBlank(categoryName)) return 0;
        QueryWrapper<Picture> qw = new QueryWrapper<>();
        qw.eq("category", categoryName);
        return pictureMapper.selectCount(qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRefreshUsageCounts() {
        long start = System.currentTimeMillis();
        List<Category> all = this.list(new QueryWrapper<Category>());
        int updated = 0;
        for (Category category : all) {
            long usage = countByCategoryName(category.getName());
            if (usage != category.getUseCount()) {
                category.setUseCount(usage);
                this.updateById(category);
                updated++;
            }
        }
        log.info("Category useCount refresh done, total={}, updated={}, cost={}ms",
                all.size(), updated, System.currentTimeMillis() - start);
    }

    @Override
    public List<CategoryVO> listHotCategories(int topN) {
        if (topN <= 0) {
            topN = HOT_TOP_N;
        }
        QueryWrapper<Category> qw = new QueryWrapper<>();
        qw.orderByDesc("use_count").last("LIMIT " + topN);
        return this.list(qw).stream().map(CategoryVO::toVO).collect(Collectors.toList());
    }
}
