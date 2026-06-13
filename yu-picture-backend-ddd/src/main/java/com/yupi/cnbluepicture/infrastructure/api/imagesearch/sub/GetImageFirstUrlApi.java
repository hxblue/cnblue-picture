package com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.cnbluepicture.infrastructure.exception.BusinessException;
import com.yupi.cnbluepicture.infrastructure.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/**
 * 从百度识图结果页提取相似图片接口地址（step 2）
 */
@Slf4j
public class GetImageFirstUrlApi {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private static final String CARD_DATA_MARKER = "window.cardData";

    public static String getImageFirstUrl(String imagePageUrl) {
        if (StrUtil.isBlank(imagePageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "百度识图结果页地址不能为空");
        }
        try (HttpResponse response = HttpRequest.get(imagePageUrl)
                .header(Header.USER_AGENT, USER_AGENT)
                .setFollowRedirects(true)
                .timeout(15_000)
                .execute()) {
            if (response.getStatus() != 200) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "获取百度识图结果页失败，HTTP 状态码：" + response.getStatus());
            }
            return extractFirstUrl(response.body());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("提取百度相似图片接口地址失败，imagePageUrl={}", imagePageUrl, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "提取百度相似图片接口地址失败");
        }
    }

    static String extractFirstUrl(String html) {
        for (Element script : Jsoup.parse(html).select("script")) {
            String scriptData = script.data();
            int markerIndex = scriptData.indexOf(CARD_DATA_MARKER);
            if (markerIndex < 0) {
                continue;
            }
            int arrayStart = scriptData.indexOf('[', markerIndex);
            int arrayEnd = findJsonArrayEnd(scriptData, arrayStart);
            if (arrayStart < 0 || arrayEnd < 0) {
                continue;
            }
            JSONArray cards = JSONUtil.parseArray(scriptData.substring(arrayStart, arrayEnd + 1));
            for (Object cardObject : cards) {
                JSONObject card = JSONUtil.parseObj(cardObject);
                if (!"simipic".equals(card.getStr("cardName"))) {
                    continue;
                }
                JSONObject templateData = card.getJSONObject("tplData");
                String firstUrl = templateData == null ? null : templateData.getStr("firstUrl");
                if (StrUtil.isNotBlank(firstUrl)) {
                    return firstUrl;
                }
            }
        }
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度识图结果页中未找到相似图片接口");
    }

    private static int findJsonArrayEnd(String text, int arrayStart) {
        if (arrayStart < 0) {
            return -1;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = arrayStart; i < text.length(); i++) {
            char current = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == '"') {
                    inString = false;
                }
                continue;
            }
            if (current == '"') {
                inString = true;
            } else if (current == '[') {
                depth++;
            } else if (current == ']' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }
}
