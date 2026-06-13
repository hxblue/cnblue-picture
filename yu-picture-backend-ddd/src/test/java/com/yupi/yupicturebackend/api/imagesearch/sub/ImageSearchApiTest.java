package com.yupi.yupicturebackend.api.imagesearch.sub;

import com.yupi.cnbluepicture.infrastructure.api.imagesearch.model.ImageSearchResult;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImageFirstUrlApi;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImageListApi;
import com.yupi.cnbluepicture.infrastructure.api.imagesearch.sub.GetImagePageUrlApi;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImageSearchApiTest {

    @Test
    void shouldParseSearchPageUrl() {
        String response = """
                {"status":0,"msg":"Success","data":{"url":"https://graph.baidu.com/s?a=1\\u0026b=2"}}
                """;

        assertEquals("https://graph.baidu.com/s?a=1&b=2", GetImagePageUrlApi.parseSearchPageUrl(response));
    }

    @Test
    void shouldExtractFirstUrlFromCardData() {
        String html = """
                <html><body><script>
                window.cardData =[
                  {"cardName":"other","tplData":{"value":"text with ] inside"}},
                  {"cardName":"simipic","tplData":{"firstUrl":"https://graph.baidu.com/ajax/pcsimi?a=1&b=2"}}
                ];
                </script></body></html>
                """;

        assertEquals("https://graph.baidu.com/ajax/pcsimi?a=1&b=2",
                GetImageFirstUrlApi.extractFirstUrl(html));
    }

    @Test
    void shouldParseSimilarImageList() {
        String response = """
                {"status":0,"data":{"list":[
                  {"thumbUrl":"https://example.com/1.jpg","fromUrl":"https://example.com/page"}
                ]}}
                """;

        List<ImageSearchResult> resultList = GetImageListApi.parseImageList(response);

        assertEquals(1, resultList.size());
        assertEquals("https://example.com/1.jpg", resultList.get(0).getThumbUrl());
        assertEquals("https://example.com/page", resultList.get(0).getFromUrl());
    }
}
