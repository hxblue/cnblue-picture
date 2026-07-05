# Task 6 brief: Scheduler class and `@EnableScheduling`

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 6

**Goal:**
1. Create `scheduler/TagCategoryUsageScheduler.java` with `@Scheduled(cron = "0 0/5 * * * ?")` method that calls both services' batchRefreshUsageCounts() and logs duration + error.
2. Add `@EnableScheduling` to `YuPictureBackendApplication.java` above `@SpringBootApplication`.

**Files:**
- Create: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/scheduler/TagCategoryUsageScheduler.java`
- Modify: `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/YuPictureBackendApplication.java`

**Scheduler code (exact):**
```java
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
```

**YuPictureBackendApplication's annotation block:**
```java
@EnableScheduling
@EnableAsync
@SpringBootApplication
@MapperScan("com.yupi.yupicturebackend.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
```
Plus the import `import org.springframework.scheduling.annotation.EnableScheduling;`.

**Verification:** `cd yu-picture-backend && mvn -q compile` exits 0. Optionally — start the server locally (java -jar or Spring Boot maven) and grep logs for "Tag/Category useCount refresh done" after ≤ 5 minutes to prove the cron fires.

**Commit message:** `feat(scheduler): TagCategoryUsageScheduler cron 0 0/5 * * * ? + @EnableScheduling on YuPictureBackendApplication`
