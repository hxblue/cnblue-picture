package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.exception.ThrowUtils;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.mapper.TagMapper;
import com.yupi.yupicturebackend.model.dto.tag.TagAddRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagEditRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagQueryRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.vo.TagVO;
import com.yupi.yupicturebackend.service.TagService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private static final int HOT_TOP_N = 20;

    @Resource
    private PictureMapper pictureMapper;

    @Override
    public boolean addTag(TagAddRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Tag existing = this.getOne(new QueryWrapper<Tag>().eq("name", name));
        ThrowUtils.throwIf(existing != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        Tag tag = new Tag();
        tag.setName(name);
        tag.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        return this.save(tag);
    }

    @Override
    public boolean editTag(TagEditRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() == null, ErrorCode.PARAMS_ERROR);
        String name = req.getName();
        ThrowUtils.throwIf(StrUtil.isBlank(name) || name.length() > 32,
                ErrorCode.PARAMS_ERROR, "名称长度需在 1-32 个字符");
        Tag existing = this.getById(req.getId());
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");
        // 改名时校验唯一
        if (!name.equals(existing.getName())) {
            Tag conflict = this.getOne(new QueryWrapper<Tag>().eq("name", name));
            ThrowUtils.throwIf(conflict != null, ErrorCode.PARAMS_ERROR, "名称已存在");
        }
        existing.setName(name);
        if (req.getColor() != null) {
            existing.setColor(StrUtil.blankToDefault(req.getColor(), "#1677ff"));
        }
        return this.updateById(existing);
    }

    @Override
    public boolean deleteTag(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Tag existing = this.getById(id);
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");
        long usage = countByTagName(existing.getName());
        ThrowUtils.throwIf(usage > 0, ErrorCode.OPERATION_ERROR,
                "该标签已被 " + usage + " 张图片使用，无法删除");
        return this.removeById(id);
    }

    @Override
    public Page<TagVO> listTagByPage(TagQueryRequest req) {
        long current = req.getCurrent();
        long size = req.getPageSize();
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        qw.like(StrUtil.isNotBlank(req.getName()), "name", req.getName());
        qw.orderBy(StrUtil.isNotEmpty(req.getSortField()),
                "ascend".equals(req.getSortOrder()),
                req.getSortField());
        Page<Tag> page = this.page(new Page<>(current, size), qw);
        Page<TagVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<TagVO> records = page.getRecords().stream().map(TagVO::toVO).collect(Collectors.toList());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public List<TagVO> listAllTags() {
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        qw.orderByAsc("createTime");
        return this.list(qw).stream().map(TagVO::toVO).collect(Collectors.toList());
    }

    @Override
    public long countByTagName(String tagName) {
        if (StrUtil.isBlank(tagName)) return 0;
        QueryWrapper<Picture> qw = new QueryWrapper<>();
        qw.like("tags", "\"" + tagName + "\"");
        return pictureMapper.selectCount(qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRefreshUsageCounts() {
        long start = System.currentTimeMillis();
        List<Tag> all = this.list(new QueryWrapper<Tag>());
        int updated = 0;
        for (Tag tag : all) {
            long usage = countByTagName(tag.getName());
            if (usage != tag.getUseCount()) {
                tag.setUseCount(usage);
                this.updateById(tag);
                updated++;
            }
        }
        log.info("Tag useCount refresh done, total={}, updated={}, cost={}ms",
                all.size(), updated, System.currentTimeMillis() - start);
    }

    @Override
    public List<TagVO> listHotTags(int topN) {
        if (topN <= 0) {
            topN = HOT_TOP_N;
        }
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        qw.orderByDesc("useCount").last("LIMIT " + topN);
        return this.list(qw).stream().map(TagVO::toVO).collect(Collectors.toList());
    }

    @Override
    public boolean existsByName(String name) {
        if (StrUtil.isBlank(name)) return false;
        return this.getOne(new QueryWrapper<Tag>().eq("name", name)) != null;
    }
}
