package com.yupi.cnbluepicture.infrastructure.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

/**
 * 阿里云百炼 AI 扩图任务请求
 */
@Data
public class CreateOutPaintingTaskRequest {

    /**
     * 扩图模型名称
     */
    private String model = "image-out-painting";

    /**
     * 输入图片信息
     */
    private Input input = new Input();

    /**
     * 扩图参数
     */
    private Parameters parameters = new Parameters();

    /**
     * 输入图片信息
     */
    @Data
    public static class Input {

        /**
         * 图片 URL 或 Base64 编码
         */
        @Alias("image_url")
        private String imageUrl;
    }

    /**
     * 扩图参数
     */
    @Data
    public static class Parameters {

        /**
         * 图片旋转角度，取值范围为 0 到 359
         */
        private Integer angle = 0;

        /**
         * 输出图片宽高比，可选值为 1:1、3:4、4:3、9:16、16:9
         */
        @Alias("output_ratio")
        private String outputRatio;

        /**
         * 水平方向扩图比例，取值范围为 1.0 到 3.0
         */
        @Alias("x_scale")
        private Double xScale = 1.0;

        /**
         * 垂直方向扩图比例，取值范围为 1.0 到 3.0
         */
        @Alias("y_scale")
        private Double yScale = 1.0;

        /**
         * 上方扩图偏移比例，取值范围为 0 到 1.0
         */
        @Alias("top_offset")
        private Double topOffset = 0.0;

        /**
         * 下方扩图偏移比例，取值范围为 0 到 1.0
         */
        @Alias("bottom_offset")
        private Double bottomOffset = 0.0;

        /**
         * 左侧扩图偏移比例，取值范围为 0 到 1.0
         */
        @Alias("left_offset")
        private Double leftOffset = 0.0;

        /**
         * 右侧扩图偏移比例，取值范围为 0 到 1.0
         */
        @Alias("right_offset")
        private Double rightOffset = 0.0;

        /**
         * 是否启用最佳质量模式
         */
        @Alias("best_quality")
        private Boolean bestQuality = false;

        /**
         * 是否限制输出图片尺寸
         */
        @Alias("limit_image_size")
        private Boolean limitImageSize = true;

        /**
         * 是否添加水印
         */
        @Alias("add_watermark")
        private Boolean addWatermark = false;
    }
}
