package com.yupi.yupicturebackend.api.aliyunai;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.cnbluepicture.infrastructure.api.aliyunai.model.CreateOutPaintingTaskRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateOutPaintingTaskRequestTest {

    @Test
    void shouldSerializeRequestWithAliyunFieldNames() {
        CreateOutPaintingTaskRequest request = new CreateOutPaintingTaskRequest();
        request.getInput().setImageUrl("https://example.com/source.png");
        request.getParameters().setOutputRatio("16:9");

        JSONObject requestJson = JSONUtil.parseObj(request);
        JSONObject input = requestJson.getJSONObject("input");
        JSONObject parameters = requestJson.getJSONObject("parameters");

        assertEquals("image-out-painting", requestJson.getStr("model"));
        assertEquals("https://example.com/source.png", input.getStr("image_url"));
        assertEquals("16:9", parameters.getStr("output_ratio"));
        assertEquals(1.0, parameters.getDouble("x_scale"));
        assertTrue(parameters.getBool("limit_image_size"));
        assertFalse(input.containsKey("imageUrl"));
        assertFalse(parameters.containsKey("outputRatio"));
    }
}
