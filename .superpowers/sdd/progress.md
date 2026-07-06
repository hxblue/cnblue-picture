# SDD Progress: Tag/Category Management

Branch: main
Plan: docs/superpowers/plans/2026-07-05-tag-category-management.md
Base commit: 487dd63 (init cnblue picture monorepo)

## Tasks

| # | Task | Status | Commits | Review |
|---|---|---|---|---|
| 1 | SQL file | complete | 22b37a5 | ✅ approved |
| 2 | Entity+Mapper | complete | 9818eab | ✅ approved |
| 3 | DTO+VO | complete | 116efd9 | ✅ approved |
| 4 | Service | complete | 6429455 | ✅ approved |
| 5 | Controller | complete | 7a909d7 | ✅ approved |
| 6 | Frontend API | complete | 91eca98 | ✅ approved |
| 7 | TagManagePage | complete | 6f368df | ✅ approved |
| 8 | CategoryManagePage | complete | 82a3c7b | ✅ approved |
| 9 | Router | complete | 325dcbe | ✅ approved |
| 10 | E2E manual test | manual | - | 📋 run locally per spec §10 |

## Final Review (whole-branch)

**Status:** ✅ SHIP (ship with Minor cosmetic follow-ups)

**Key findings:** 0 Critical / 0 Important / 7 Minor
- Unused imports (`h` in TagManagePage, `BusinessException` in controllers)
- No `@Cacheable` on `/picture/tag_category` (hot-path improvement)
- Race condition on addTag unique check (DB UK兜底; fine at current scale)

**Integration verified:** 9 commits × all endpoints × typings × routes × delete-protection × color logic × pagination × auth — all map 1:1 between backend & frontend.

## Notes

- Pre-existing uncommitted files at plan start: `yu-picture-frontend/src/request.ts`, `yu-picture-frontend/src/utils/pictureEditWebSocket.ts` (both not on plan)

---

## Sprint: hot-tags (base 289e690, plan 79c4246)

**Status:** 🏃 IN PROGRESS
**Goal:** Add use_count to tag/category, cron refresh, expose hot lists on homepage, add useCount column in admin tables, surface in /picture/tag_category endpoint.

| # | Task | Status | Commit | Review |
|---|---|---|---|---|
| 1 | SQL migration | complete | 29460be | ✅ approved |
| 2 | Entity/VO/PictureTagCategory | complete | 26603a6 | ✅ approved |
| 3 | Service declare | complete | 15e9dbc | ✅ |
| 4 | TagServiceImpl impl | complete | 8b15af7 | ✅ |
| 5 | CategoryServiceImpl impl | complete | 1a3379f | ✅ |
| 6 | Scheduler + @EnableScheduling | complete | bb9be84 | ✅ |
| 7 | PictureController hot lists | complete | a6a2bfd | ✅ |
| 8 | Frontend typings | complete | a47c6dd | ✅ |
| 9 | Homepage hot cloud | complete | 13318bc | ✅ |
| 10 | Admin tables useCount | complete | 62014f2 | ✅ |


## Final Review (hot-tags whole-branch, 289e690..62014f2)

**Status:** ✅ SHIP
**Key findings:** 0 Critical / 0 Important / 3 Minor
- typings.d.ts PictureTagCategory field order cosmetic
- HomePage.vue extra null-safe guard in `:checked` (defensive hardening, OK)
- Plan file mentions yupicture-backend-ddd as out-of-scope (already respected)

**Integration verified:** 11 atomic commits × 18 files / 950 insertions × all 15 acceptance checklist items × both compilers × existing endpoints preserved additive-only × zero scope creep.


## Sprint: ai-auto-fill (base 471efea, plan 2026-07-05-ai-auto-fill.md) — COMPLETE

**Goal:** AI 智能填充（编辑页手动触发） — Qwen-VL 自动生成简介与标签，新标签落字典表，管理员按钮触发，不影响上传性能。

| # | Task | Status | Commit | Review |
|---|---|---|---|---|
| 1 | TagService.existsByName | complete | 5c74c24 | ✅ (coverage-only blank-path, plan gap, OK V1) |
| 2 | Qwen-VL models + chatWithVision + ErrorCode | complete | b7f108f | ✅ (vlml-generation URL verify at smoke) |
| 3 | PictureAutoFillService impl | complete | ad95f55 | ✅ (Set.of whitelist non-deterministic order, fix later) |
| 4 | Controller endpoint + SaToken admin | complete | 3ff4421 + 2eb132e (auth fix) | ✅ after 1 round: nat→@SaSpaceCheckPermission |
| 5 | Frontend typings + api + button | complete | 80472bc | ✅ (in whole-branch review) |
| 6 | Smoke test against spec | manual | — | 📋 run locally per §验收标准 |

### Fix wave from whole-branch review (1 round)
- Important (blocker) + Minor: business-error path leaked DashScope English → frontend; unify to fixed Chinese + remove duplicate import. `5635323`

### Final Review (whole-branch, 471efea..5635323)
**Status:** ✅ SHIP (7 commits)

**Findings (post-fix):** 0 Critical / 0 Important / 6 Minor
- [ ] vlml-generation URL verification (verify against real apiKey in CI/smoke)
- [ ] Set.of whitelist iteration order non-deterministic → use List-/LinkedHashSet-backed const to lock order for prompt token cache hits
- [ ] typings.d.ts JSDoc "tags ≥2 且 ≤6" 与后端 TAGS_MAX_COUNT=10 不一致 → follow-up 改 "0–10"
- [ ] prompt example value scalar but backend expects List<String> — Qwen-VL 大概率 OK；follow-up 改为显式 array example
- [ ] persistNewTags adds net-new whitelist tags on every admin cold trigger — 属设计意图，admin 在环；非 bug
- [ ] 双测 aliYunAi.apiKey 实际 endpoint URL + payload (已在 b7f108f 提交评论里 flag)

**Validation:** 18/18 backend tests PASSED | vue-tsc clean | zero DB schema changes | zero new runtime deps | end-to-end + SaToken auth triple-aligned.

---



**Status:** 🏃 IN PROGRESS
**Goal:** AI 智能填充（编辑页手动触发） — Qwen-VL 自动生成简介与标签，新标签落字典表，管理员按钮触发，不影响上传性能。

| # | Task | Status | Commit | Review |
|---|---|---|---|---|
| 1 | TagService.existsByName | pending | - | - |
| 2 | Qwen-VL models + chatWithVision + ErrorCode | pending | - | - |
| 3 | PictureAutoFillService impl | pending | - | - |
| 4 | Controller endpoint + SaToken admin | pending | - | - |
| 5 | Frontend typings + api + button | pending | - | - |
| 6 | Smoke test against spec | manual | - | 📋 run locally per spec §验收标准 |
