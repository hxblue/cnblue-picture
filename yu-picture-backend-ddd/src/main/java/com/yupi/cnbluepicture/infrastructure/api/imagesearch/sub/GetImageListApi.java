package com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.model.ImageSearchResult;
import com.yupi.cnbluepicture.infrastructure.exception.BusinessException;
import com.yupi.cnbluepicture.infrastructure.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 获取百度相似图片列表（step 3）
 */
@Slf4j
public class GetImageListApi {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    public static List<ImageSearchResult> getImageList(String firstUrl) {
        if (StrUtil.isBlank(firstUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "相似图片接口地址不能为空");
        }
        try (HttpResponse response = HttpRequest.get(firstUrl)
                .header(Header.USER_AGENT, USER_AGENT)
                .header(Header.REFERER, "https://graph.baidu.com/")
                .timeout(15_000)
                .execute()) {
            if (response.getStatus() != 200) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "获取相似图片列表失败，HTTP 状态码：" + response.getStatus());
            }
            return parseImageList(response.body());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取百度相似图片列表失败，firstUrl={}", firstUrl, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取百度相似图片列表失败");
        }
    }

    static List<ImageSearchResult> parseImageList(String responseBody) {
        JSONObject result = JSONUtil.parseObj(responseBody);
        Integer status = result.getInt("status");
        if (status == null || status != 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度相似图片接口返回异常");
        }
        JSONObject data = result.getJSONObject("data");
        JSONArray list = data == null ? null : data.getJSONArray("list");
        List<ImageSearchResult> imageList = list == null
                ? List.of()
                : JSONUtil.toList(list, ImageSearchResult.class);
        if (CollUtil.isEmpty(imageList)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度未返回相似图片");
        }
        return imageList;
    }
}
