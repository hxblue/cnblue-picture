package com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub;

import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.cnbluepicture.infrastructure.exception.BusinessException;
import com.yupi.cnbluepicture.infrastructure.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;

/**
 * 获取百度识图结果页地址（step 1）
 */
@Slf4j
public class GetImagePageUrlApi {

    private static final String BAIDU_UPLOAD_URL = "https://graph.baidu.com/upload";

    private static final String BAIDU_INDEX_URL = "https://graph.baidu.com/pcpage/index?tpl_from=pc";

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    /**
     * 百度网页端安全 SDK 不可用时使用的兼容值。
     */
    private static final String ACS_TOKEN_FALLBACK = "601";

    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024L;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");

    /**
     * 根据图片 URL 获取百度识图结果页地址。
     *
     * <p>百度当前的 PC_UPLOAD_URL 模式会返回 status=1002，因此这里先下载图片，
     * 再按网页端的本地图片上传协议提交。</p>
     */
    public static String getImagePageUrl(String imageUrl) {
        try {
            validateImageUrl(imageUrl);
            byte[] imageBytes = downloadImage(imageUrl);
            String imageType = getImageType(imageBytes);
            return uploadImage(imageBytes, imageType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("百度识图搜索失败，imageUrl={}", imageUrl, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度识图搜索失败");
        }
    }

    private static void validateImageUrl(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        }
        try {
            URL url = new URL(imageUrl);
            String protocol = url.getProtocol();
            if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址仅支持 HTTP 或 HTTPS 协议");
            }
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址格式错误");
        }
    }

    private static byte[] downloadImage(String imageUrl) {
        try (HttpResponse response = HttpRequest.get(imageUrl)
                .header(Header.USER_AGENT, USER_AGENT)
                .setFollowRedirects(true)
                .timeout(10_000)
                .execute()) {
            if (response.getStatus() < 200 || response.getStatus() >= 300) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "下载图片失败，HTTP 状态码：" + response.getStatus());
            }
            long contentLength = response.contentLength();
            if (contentLength > MAX_IMAGE_SIZE) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片大小不能超过 10 MB");
            }
            byte[] imageBytes = response.bodyBytes();
            if (imageBytes == null || imageBytes.length == 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片内容为空");
            }
            if (imageBytes.length > MAX_IMAGE_SIZE) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片大小不能超过 10 MB");
            }
            return imageBytes;
        }
    }

    private static String getImageType(byte[] imageBytes) {
        String imageType = FileTypeUtil.getType(new ByteArrayInputStream(imageBytes));
        if (StrUtil.isBlank(imageType) || !ALLOWED_IMAGE_TYPES.contains(imageType.toLowerCase())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片格式不支持");
        }
        return imageType.toLowerCase();
    }

    private static String uploadImage(byte[] imageBytes, String imageType) {
        String uploadUrl = BAIDU_UPLOAD_URL + "?uptime=" + System.currentTimeMillis();
        try (HttpResponse response = HttpRequest.post(uploadUrl)
                .header(Header.USER_AGENT, USER_AGENT)
                .header(Header.ACCEPT, "*/*")
                .header(Header.REFERER, BAIDU_INDEX_URL)
                .header(Header.ORIGIN, "https://graph.baidu.com")
                .header("Acs-Token", ACS_TOKEN_FALLBACK)
                .form("image", imageBytes, "image." + imageType)
                .form("tn", "pc")
                .form("from", "pc")
                .form("image_source", "PC_UPLOAD_FILE")
                .timeout(30_000)
                .execute()) {
            if (response.getStatus() != 200) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "百度识图接口调用失败，HTTP 状态码：" + response.getStatus());
            }
            return parseSearchPageUrl(response.body());
        }
    }

    static String parseSearchPageUrl(String responseBody) {
        JSONObject result = JSONUtil.parseObj(responseBody);
        Integer status = result.getInt("status");
        if (status == null || status != 0) {
            String message = StrUtil.blankToDefault(result.getStr("msg"), "未知错误");
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度识图接口返回错误：" + message);
        }
        JSONObject data = result.getJSONObject("data");
        String searchPageUrl = data == null ? null : data.getStr("url");
        if (StrUtil.isBlank(searchPageUrl)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "百度识图未返回结果页地址");
        }
        return searchPageUrl;
    }

    public static void main(String[] args) {
        String imageUrl = "https://www.codefather.cn/logo.png";
        System.out.println(getImagePageUrl(imageUrl));
    }
}
