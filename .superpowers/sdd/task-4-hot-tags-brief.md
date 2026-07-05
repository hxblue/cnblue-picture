# Task 4 brief: TagServiceImpl implements the new methods

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 4

**Goal:** Add `@Slf4j`, `HOT_TOP_N = 20` constant, and two `@Override` methods:
```java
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
    if (topN <= 0) topN = HOT_TOP_N;
    QueryWrapper<Tag> qw = new QueryWrapper<>();
    qw.orderByDesc("use_count").last("LIMIT " + topN);
    return this.list(qw).stream().map(TagVO::toVO).collect(Collectors.toList());
}
```

**Files (modify):**
- `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/service/impl/TagServiceImpl.java`

**Constraints:**
- Add imports only if missing (`lombok.extern.slf4j.Slf4j`, `org.springframework.transaction.annotation.Transactional`).
- Keep `@Service` annotation; add `@Slf4j` directly above it.
- Use `countByTagName(String)` (existing private method) — no re-implementation.
- `.last("LIMIT " + topN)` is a SQL tail injection; only accept the integer `topN` after a guard `if (topN <= 0) topN = HOT_TOP_N;` ceiling (so malicious values cannot open a huge LIMIT). Hotlist is 20 items max.

**Verification:** `cd yu-picture-backend && mvn -q compile` — expect the previous UnsupportedOperationException-style error from Task 3 to disappear. CategoryServiceImpl should still error (handled in Task 5).

**Commit message:** `feat(backend): TagServiceImpl implements batchRefreshUsageCounts + listHotTags(TOP 20) driven by use_count`
