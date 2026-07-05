# Task 8 brief: Frontend typings extend TagVO / CategoryVO / PictureTagCategory

**Full spec:** docs/superpowers/plans/2026-07-05-hot-tags-plan.md § Task 8

**Goal:** Update `yu-picture-frontend/src/api/typings.d.ts`:
- Add `useCount?: number;` to `TagVO` and `CategoryVO`.
- Add/update `PictureTagCategory` type to include `hotTagList?: TagVO[]` and `hotCategoryList?: CategoryVO[]`.

**Files (modify):**
- `yu-picture-frontend/src/api/typings.d.ts`

**Verification:** `cd yu-picture-frontend && npx vue-tsc --noEmit` — exit 0.

**Commit message:** `feat(frontend): extend TagVO/CategoryVO/PictureTagCategory typings with useCount & hot lists`
