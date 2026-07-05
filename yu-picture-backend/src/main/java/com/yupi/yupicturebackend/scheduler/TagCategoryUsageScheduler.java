package com.yupi.yupicturebackend.scheduler;

import com.yupi.yupicturebackend.service.CategoryService;
import com.yupi.yupicturebackend.service.TagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

@Slf4j
@Component
public class TagCategoryUsageScheduler {

    @Resource private TagService tagService;
    @Resource private CategoryService categoryService;

    /**
     * Refresh every 5 minutes on 0/5/10... mark. Work per round << period,
     * so overlap is impossible; no distributed lock needed.
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void refreshTagAndCategoryUsage() {
        long start = System.currentTimeMillis();
        try {
            tagService.batchRefreshUsageCounts();
            categoryService.batchRefreshUsageCounts();
            log.info("Tag/Category useCount refresh done, total cost {}ms",
                    System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("Tag/Category useCount refresh failed after {}ms",
                    System.currentTimeMillis() - start, e);
        }
    }
}
