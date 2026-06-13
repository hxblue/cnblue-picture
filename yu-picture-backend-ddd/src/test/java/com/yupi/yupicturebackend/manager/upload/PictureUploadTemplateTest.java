package com.yupi.yupicturebackend.manager.upload;

import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.yupi.cnbluepicture.infrastructure.manager.upload.PictureUploadTemplate;
import com.yupi.cnbluepicture.infrastructure.manager.upload.model.dto.file.UploadPictureResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PictureUploadTemplateTest {

    @Test
    void setPicColorStoresAverageColorWithoutOverwritingFormat() {
        ImageInfo imageInfo = new ImageInfo();
        imageInfo.setAve("0xA1B2C3");
        UploadPictureResult uploadPictureResult = new UploadPictureResult();
        uploadPictureResult.setPicFormat("webp");

        PictureUploadTemplate.setPicColor(uploadPictureResult, imageInfo);

        assertEquals("0xA1B2C3", uploadPictureResult.getPicColor());
        assertEquals("webp", uploadPictureResult.getPicFormat());
    }

    @Test
    void setPicColorKeepsMissingColorAsNull() {
        ImageInfo imageInfo = new ImageInfo();
        UploadPictureResult uploadPictureResult = new UploadPictureResult();

        PictureUploadTemplate.setPicColor(uploadPictureResult, imageInfo);

        assertNull(uploadPictureResult.getPicColor());
    }
}
