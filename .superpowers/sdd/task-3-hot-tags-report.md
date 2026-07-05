## Task 3 report
- Status: done
- Commit: 15e9dbc
- Test summary: `mvn -q compile` produced exactly 2 errors, both at the impl classes — CategoryServiceImpl and TagServiceImpl "未覆盖 abstract 方法 listHotCategories(int) / listHotTags(int)." Zero errors elsewhere (controllers, mappers, VOs, entities all OK). Existing methods untouched.
- Concerns: none — `List`, `TagVO`, `CategoryVO` were already imported in both interfaces, no new imports needed. Signatures match Tasks 4 & 5 contract.
