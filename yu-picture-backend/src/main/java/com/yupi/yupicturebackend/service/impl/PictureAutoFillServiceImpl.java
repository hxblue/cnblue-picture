package com.yupi.yupicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.yupi.yupicturebackend.api.aliyunai.AliYunAiApi;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.exception.ErrorCode;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.Tag;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.PictureAutoFillService;
import com.yupi.yupicturebackend.service.TagService;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Slf4j
@Service
public class PictureAutoFillServiceImpl implements PictureAutoFillService {

    /** V1 写死的合法标签白名单，AI 自创的非 whitelist 标签直接丢弃。 */
    private static final Set<String> TAG_WHITELIST = Set.of(
            "热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "简历", "创意"
    );

    private static final int INTRO_MAX_LEN = 800;
    private static final int TAGS_MAX_COUNT = 10;
    private static final int TAG_MAX_LEN = 64;
    private static final Pattern TAG_SANITIZE_PATTERN =
            Pattern.compile("[^\\u4e00-\\u9fa5a-zA-Z0-9_\\-]");
    private static final String[] COLOR_PALETTE = {
            "#1677ff", "#52c41a", "#fa8c16", "#eb2f96", "#722ed1", "#13c2c2", "#f5222d"
    };

    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private TagService tagService;

    @Override
    public AutoFillResponse autoFill(AutoFillRequest request, User loginUser) {
        long start = System.currentTimeMillis();
        // 1. 参数校验
        if (request == null || request.getPictureId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        }
        Long pictureId = request.getPictureId();

        // 2. 查 picture, null → NOT_FOUND_ERROR("图片不存在")
        Picture picture = pictureMapper.selectById(pictureId);
        if (picture == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }

        // 3. URL 校验: blank → PARAMS_ERROR
        String imageUrl = picture.getUrl();
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片 URL 为空，无法送给 AI");
        }

        // 4. 拼 system prompt — 白名单拼进 prompt 字符串
        String whitelistPrompt = String.join("、", TAG_WHITELIST);
        String prompt = ("你是一个图片元数据标注助手。请看这张图片，输出一个 JSON："
                + "{\"introduction\":\"一句话中文简介，<=30字\",\"tags\":\"从下列标签中选1-5个：" + whitelistPrompt + "。只返回白名单内的标签。\"}\n"
                + "要求：只返回 JSON，不要 markdown 代码块");

        // 5. 调 AI
        QwenVlChatResponse aiResp;
        try {
            aiResp = aliYunAiApi.chatWithVision(imageUrl, prompt);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("AutoFill AI call failed: pictureId={}, err={}", pictureId, e.toString());
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 服务暂时不可用，请手动填写");
        }

        // 6. 抓首条 text
        String rawText = aiResp.firstText();
        if (StrUtil.isBlank(rawText)) {
            throw new BusinessException(ErrorCode.AI_AUTO_FILL_ERROR, "AI 返回内容为空");
        }

        // 7. 解析 JSON（剥 ```json fence）
        AiJson aiJson = parseAiJson(rawText.trim());

        // 8. sanitize
        String introduction = sanitizeIntroduction(aiJson.introduction);
        List<String> sanitizedTags = sanitizeTags(aiJson.tags);

        // 9. persistNewTags — 仅 whitelist 交集
        List<String> createdNewTags = persistNewTags(sanitizedTags);

        // 10. build response
        AutoFillResponse resp = new AutoFillResponse();
        resp.setIntroduction(introduction);
        resp.setTags(sanitizedTags);
        resp.setCreatedNewTags(createdNewTags);

        // 11. log.info
        QwenVlChatResponse.UsageToken u = aiResp.getUsage();
        log.info("AutoFill done: userId={}, pictureId={}, tags={}, newTags={}, inputTokens={}, outputTokens={}, cost={}ms",
                loginUser == null ? null : loginUser.getId(),
                pictureId, sanitizedTags, createdNewTags,
                u == null ? null : u.getInputTokens(),
                u == null ? null : u.getOutputTokens(),
                System.currentTimeMillis() - start);

        return resp;
    }

    /** 解析 AI 返回的 JSON 文本。剥 ```json``` fence；解析失败返回空 AiJson。 */
    private AiJson parseAiJson(String text) {
        try {
            String cleaned = text;
            if (cleaned.startsWith("```")) {
                int firstNewline = cleaned.indexOf('\n');
                int lastFence = cleaned.lastIndexOf("```");
                if (firstNewline >= 0 && lastFence > firstNewline) {
                    cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
                }
            }
            if (!JSONUtil.isTypeJSON(cleaned)) {
                log.warn("AutoFill AI response is not JSON: {}", cleaned);
                return new AiJson();
            }
            return JSONUtil.toBean(cleaned, AiJson.class);
        } catch (Exception e) {
            log.warn("AutoFill AI JSON parse failed: text={}, err={}", text, e.toString());
            return new AiJson();
        }
    }

    private String sanitizeIntroduction(String raw) {
        if (StrUtil.isBlank(raw)) return null;
        String trimmed = raw.trim();
        if (trimmed.length() > INTRO_MAX_LEN) {
            trimmed = trimmed.substring(0, INTRO_MAX_LEN);
        }
        return trimmed;
    }

    /**
     * tags 清洗流水线：① dedupe 保序（LinkedHashSet）② TAG_SANITIZE_PATTERN 清洗
     * ③ 长度 TAG_MAX_LEN 上限 ④ '∈ TAG_WHITELIST' 才保留 ⑤ 数量 TAGS_MAX_COUNT 上限
     */
    private List<String> sanitizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) return Collections.emptyList();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String raw : rawTags) {
            if (StrUtil.isBlank(raw)) continue;
            String cleaned = TAG_SANITIZE_PATTERN.matcher(raw.trim()).replaceAll("");
            if (StrUtil.isBlank(cleaned)) continue;
            if (cleaned.length() > TAG_MAX_LEN) {
                cleaned = cleaned.substring(0, TAG_MAX_LEN);
            }
            if (!TAG_WHITELIST.contains(cleaned)) continue;
            seen.add(cleaned);
            if (seen.size() >= TAGS_MAX_COUNT) break;
        }
        return new ArrayList<>(seen);
    }

    /**
     * 仅作用于 whitelist 内的 tag；whitelist+X 交集 && !existsByName → save。
     * 每个 save 单独 try/catch，UNIQUE 冲突按 warn 处理不阻断主流程。
     */
    private List<String> persistNewTags(List<String> sanitizedTags) {
        if (sanitizedTags.isEmpty()) return Collections.emptyList();
        List<String> created = new ArrayList<>(sanitizedTags.size());
        for (String name : sanitizedTags) {
            try {
                if (!tagService.existsByName(name)) {
                    Tag tag = new Tag();
                    tag.setName(name);
                    tag.setColor(COLOR_PALETTE[ThreadLocalRandom.current().nextInt(COLOR_PALETTE.length)]);
                    tagService.save(tag);
                    created.add(name);
                }
            } catch (Exception e) {
                log.warn("AutoFill persistNewTag conflict or failure, name={}, err={}", name, e.toString());
            }
        }
        return created;
    }

    /** 内部 POJO 映射 AI 返回的 JSON */
    @Data
    static class AiJson {
        private String introduction;
        private List<String> tags;
    }
}
