package com.yupi.cnbluepicture.infrastructure.api.imagesearch;

import com.yupi.cnbluepicture.infrastructure.api.imagesearch.model.ImageSearchResult;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImageFirstUrlApi;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImageListApi;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImagePageUrlApi;

import java.util.List;

/**
 * 百度以图搜图调用入口
 */
public class ImageSearchApiFacade {


    /**
     * 搜索图片
     *
     * @param imageUrl
     * @return
     */
    public static List<ImageSearchResult> searchImage(String imageUrl) {
        String imagePageUrl = GetImagePageUrlApi.getImagePageUrl(imageUrl);
        String firstUrl = GetImageFirstUrlApi.getImageFirstUrl(imagePageUrl);
        return GetImageListApi.getImageList(firstUrl);
    }

    public static void main(String[] args) {
        List<ImageSearchResult> resultList = searchImage("https://www.codefather.cn/logo.png");
        resultList.forEach(System.out::println);
    }
}
