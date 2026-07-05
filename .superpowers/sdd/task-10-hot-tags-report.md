# Task 10 report

- Status: done
- Commit: 62014f2 ("feat(frontend): tag/category admin tables add useCount column with default useCount desc sort")
- Test summary: `vue-tsc --noEmit` exit 0 after edits.
- Concerns: none for this task. Note: task scope is purely frontend — assumes the backend `TagQueryRequest.sortField` and `CategoryQueryRequest.sortField` already accept arbitrary source columns and that `qw.orderBy(req.getSortField())` exists in `listTagByPage` / `listCategoryByPage` (confirmed in brief). Manual verification of sort ordering at runtime is backend-dependent and not covered here.
