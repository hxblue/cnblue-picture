# Task 2 Report: Tag Entity + Mapper

## Status

DONE

## Commit

`9818eab0c9b1938ce4935f86f3f165955dfa57b6` on branch `main`

```
feat(backend): 添加 Tag/Category Entity 与 Mapper
```

## Files Created

1. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Tag.java`
2. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/model/entity/Category.java`
3. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/TagMapper.java`
4. `yu-picture-backend/src/main/java/com/yupi/yupicturebackend/mapper/CategoryMapper.java`

## Self-Review

- Both entities match the brief exactly: `@TableName(value = "tag"/"category")`, `@Data`, `@TableId(type = IdType.AUTO)`, fields `id`, `name`, `color`, `createTime`, `updateTime`, `@TableLogic isDelete`.
- Both entity files mirror the existing `Picture.java` annotation pattern (no Javadoc optional fields like Picture had; brief-specified content is the source of truth — followed verbatim).
- Both mapper interfaces match the brief and follow `PictureMapper.java` pattern with `extends BaseMapper<T>`.
- No compilation blockers identified. Self-review clean.

## Notes

- Branch is `main` (remote-tracking `origin/master`). Commit successfully placed per brief instructions.
- Working copy contains unrelated, untracked frontend changes (`request.ts`, `pictureEditWebSocket.ts`) not part of this task — not included in the commit per brief scope.
