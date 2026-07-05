## Whole-branch review (hot-tags sprint, 289e690..62014f2)

Files reviewed: 18 files (per diff stat)
- docs/superpowers/plans/2026-07-05-hot-tags-plan.md (new, 716 lines)
- sql/migrate_20260705_use_count.sql (new, 8 lines)
- yu-picture-backend/.../YuPictureBackendApplication.java (+2)
- yu-picture-backend/.../controller/PictureController.java (+2)
- yu-picture-backend/.../model/entity/Category.java (+1)
- yu-picture-backend/.../model/entity/Tag.java (+1)
- yu-picture-backend/.../model/vo/CategoryVO.java (+1)
- yu-picture-backend/.../model/vo/PictureTagCategory.java (+5)
- yu-picture-backend/.../model/vo/TagVO.java (+1)
- yu-picture-backend/.../scheduler/TagCategoryUsageScheduler.java (new, 35 lines)
- yu-picture-backend/.../service/CategoryService.java (+6)
- yu-picture-backend/.../service/TagService.java (+6)
- yu-picture-backend/.../service/impl/CategoryServiceImpl.java (+33)
- yu-picture-backend/.../service/impl/TagServiceImpl.java (+33)
- yu-picture-frontend/src/api/typings.d.ts (+6/-3)
- yu-picture-frontend/src/pages/HomePage.vue (+85)
- yu-picture-frontend/src/pages/admin/CategoryManagementSection.vue (+6/-3)
- yu-picture-frontend/src/pages/admin/TagManagementSection.vue (+6/-3)

### Critical findings (blockers)
- None

### Important findings (should fix before merge)
- None

### Minor findings (may fix later, log to .superpowers/sdd/progress.md)
- typings.d.ts `PictureTagCategory.tagList` / `categoryList` lines swapped order (cosmetic; hotTagList/hotCategoryList insertion point sits between them). Functionally irrelevant, no runtime impact.
- HomePage.vue line 1066: `:checked` expression widened to `tag.name ? selectedTagList[tagList.indexOf(tag.name)] : false` — one extra null-safe guard compared to the spec's literal transcription. Defensive, consistent with optional-typed `TagVO.name`. Not a deviation, just a small hardening.
- Plan file itself mentions `yu-picture-backend-ddd` only as an out-of-scope constraint; the directory exists in the repo but receives zero code changes (diff is clean).

### Spec coverage matrix
| Design spec section | Covered? (Y/N) | Implementing file(s) |
|---|---|---|
| SQL migration | Y | sql/migrate_20260705_use_count.sql |
| Entity/VO fields | Y | Tag.java, Category.java, TagVO.java, CategoryVO.java |
| Service batch methods | Y | TagServiceImpl.java, CategoryServiceImpl.java |
| Service listHot methods | Y | TagServiceImpl.java, CategoryServiceImpl.java |
| Scheduler | Y | TagCategoryUsageScheduler.java, YuPictureBackendApplication.java |
| Controller hot lists | Y | PictureController.java, PictureTagCategory.java |
| Frontend typings | Y | typings.d.ts |
| Homepage cloud | Y | HomePage.vue |
| Admin tables column+sort | Y | TagManagementSection.vue, CategoryManagementSection.vue |

### Acceptance checklist walk-through

**Backend**
1. SQL `use_count` BIGINT NOT NULL DEFAULT 0 on both `tag` and `category` — confirmed in migrate_20260705_use_count.sql.
2. Entity `Tag`/`Category` field `private Long useCount;` placed between `updateTime` and `@TableLogic` — confirmed.
3. VO `TagVO`/`CategoryVO` field `private Long useCount;` added between `color` and `createTime`; `toVO()` bodies unchanged — confirmed (diff shows no `toVO` line changes).
4. `PictureTagCategory` imports `TagVO`/`CategoryVO`/`List`, adds `hotTagList`/`hotCategoryList` — confirmed.
5. Service interface declares `void batchRefreshUsageCounts()`, `List<TagVO> listHotTags(int topN)`, `List<CategoryVO> listHotCategories(int topN)` — confirmed in TagService.java / CategoryServiceImpl.java.
6. TagServiceImpl + CategoryServiceImpl implement both methods, `@Slf4j` on class, `@Transactional(rollbackFor = Exception.class)` on batch method, `HOT_TOP_N = 20` constant used as default — confirmed.
7. Scheduler `@Scheduled(cron = "0 0/5 * * * ?")` exact; try/catch logs duration via `log.info` on success and `log.error` on failure — confirmed.
8. `YuPictureBackendApplication.java`: `@EnableScheduling` added directly above `@EnableAsync`; other annotations (`@SpringBootApplication`, `@MapperScan`, `@EnableAspectJAutoProxy`) unchanged — confirmed.
9. `PictureController#listPictureTagCategory`: original two stream-based `setTagList` / `setCategoryList` assignments preserved; `setHotTagList` + `setHotCategoryList` added after them — confirmed.

**Frontend**
10. typings.d.ts: `TagVO.useCount?: number`, `CategoryVO.useCount?: number`, `PictureTagCategory.hotTagList?: TagVO[]` / `hotCategoryList?: CategoryVO[]` — confirmed.
11. HomePage.vue: `hotTagList` / `hotCategoryList` refs declared; populated inside `getTagCategoryOptions` after the existing `categoryList.value` assignment; new `<section class="hot-cloud">` placed between `home-hero` closing `</section>` and `<section class="filter-panel">` opening — confirmed.
12. TagManagementSection + CategoryManagementSection: `useCount` column added between `name` and `createTime` entries; default `sortField: 'useCount'` / `sortOrder: 'descend'`; body-cell branch `v-else-if="column.dataIndex === 'useCount'"` rendering `record.useCount ?? 0` — confirmed.

**Integration**
13. Backend compile: implied by per-task `mvn -q compile` clean reports.
14. Frontend compile: implied by per-task `vue-tsc --noEmit` clean reports.
15. Existing endpoints unchanged: `/tag/list/all`, `/tag/list/page`, `/category/list/all`, `/category/list/page` are NOT in the diff file list — confirmed additive-only.

### Global constraints check
- Scope creep: 18 files touched, all 18 justified per spec. ✅
- `yu-picture-backend-ddd` zero changes: diff only mentions the name inside the plan markdown; module is untouched. ✅
- Existing endpoint preservation: not in diff. ✅
- Column default 0 NOT NULL: confirmed in SQL. ✅
- Entity `useCount` Long nullable: `private Long useCount;` (boxed). ✅
- 1 task = 1 atomic commit: 11 commits (1 plan + 10 tasks). ✅
- Commit message prefixes correct (feat(sql)/feat(backend)/feat(scheduler)/feat(frontend)). ✅

### Spec compliance verdict: ✅ PASS
### Code quality verdict: APPROVED
### Decision: SHIP

Recommended fixup log path: `.superpowers/sdd/review-final-hot-tags.md`
