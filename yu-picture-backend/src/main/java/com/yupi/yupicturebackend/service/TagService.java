package com.yupi.yupicturebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.model.dto.tag.TagAddRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagEditRequest;
import com.yupi.yupicturebackend.model.dto.tag.TagQueryRequest;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.vo.TagVO;

import java.util.List;

public interface TagService extends IService<Tag> {
    boolean addTag(TagAddRequest req);
    boolean editTag(TagEditRequest req);
    boolean deleteTag(Long id);
    Page<TagVO> listTagByPage(TagQueryRequest req);
    List<TagVO> listAllTags();
    long countByTagName(String tagName);

    /** Refresh every tag useCount from the picture.tags JSON column. Transactional at ServiceImpl level. */
    void batchRefreshUsageCounts();

    /** Return the top-N tags sorted by use_count DESC, LIMIT applied in SQL. */
    List<TagVO> listHotTags(int topN);

    /**
     * 内部使用：按标签名精确查询是否存在（不校验业务逻辑）。
     * 供 useCount 刷新 / AI 自动填充查重等内部调用。
     */
    boolean existsByName(String name);
}
