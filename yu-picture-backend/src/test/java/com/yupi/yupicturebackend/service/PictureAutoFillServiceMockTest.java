package com.yupi.yupicturebackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yupi.yupicturebackend.api.aliyunai.AliYunAiApi;
import com.yupi.yupicturebackend.api.aliyunai.model.QwenVlChatResponse;
import com.yupi.yupicturebackend.exception.BusinessException;
import com.yupi.yupicturebackend.mapper.PictureMapper;
import com.yupi.yupicturebackend.model.dto.picture.AutoFillRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.AutoFillResponse;
import com.yupi.yupicturebackend.service.impl.PictureAutoFillServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class PictureAutoFillServiceMockTest {

    @Mock
    private PictureMapper pictureMapper;

    @Mock
    private AliYunAiApi aliYunAiApi;

    @Mock
    private TagService tagService;

    @InjectMocks
    private PictureAutoFillServiceImpl sut;

    private static User admin() {
        User admin = new User();
        admin.setId(1L);
        admin.setUserRole("admin");
        return admin;
    }

    private static AutoFillRequest req(long pictureId) {
        AutoFillRequest req = new AutoFillRequest();
        req.setPictureId(pictureId);
        return req;
    }

    private static QwenVlChatResponse aiResp(String jsonText) {
        QwenVlChatResponse aiResp = new QwenVlChatResponse();
        QwenVlChatResponse.Output output = new QwenVlChatResponse.Output();
        QwenVlChatResponse.Choice choice = new QwenVlChatResponse.Choice();
        QwenVlChatResponse.Message msg = new QwenVlChatResponse.Message();
        QwenVlChatResponse.ContentItem ci = new QwenVlChatResponse.ContentItem();
        ci.setText(jsonText);
        msg.setContent(List.of(ci));
        choice.setMessage(msg);
        output.setChoices(List.of(choice));
        aiResp.setOutput(output);
        return aiResp;
    }

    /** Cycle 1: picture not found throws; AI not called. */
    @Test
    void pictureNotExist_throwsNotFound() {
        when(pictureMapper.selectById(999L)).thenReturn(null);

        assertThatThrownBy(() -> sut.autoFill(req(999L), admin()))
                .isInstanceOf(BusinessException.class);

        verify(aliYunAiApi, never()).chatWithVision(any(), any());
    }

    /** Cycle 2: blank picture URL throws; AI not called. */
    @Test
    void blankImageUrl_throwsParamsError() {
        Picture pic = new Picture();
        pic.setId(7L);
        pic.setUrl("   ");
        pic.setUserId(1L);
        when(pictureMapper.selectById(7L)).thenReturn(pic);

        assertThatThrownBy(() -> sut.autoFill(req(7L), admin()))
                .isInstanceOf(BusinessException.class);

        verify(aliYunAiApi, never()).chatWithVision(any(), any());
    }

    /** Cycle 3: AI returns JSON with one whitelisted tag (existing) and one new tag (non-whitelisted is filtered).
     *  Brief requires whitelist filtering; here we test that for the persisted-new-tag path we use a tag AI returns
     *  that happens to be in the whitelist but just doesn't exist in DB yet — createdNewTags reflects it. */
    @Test
    void aiReturnsJsonWithNewTag_createsTagAndReturnsInCreatedNewTags() {
        Picture pic = new Picture();
        pic.setId(3L);
        pic.setUrl("https://example.com/a.png");
        pic.setUserId(1L);
        when(pictureMapper.selectById(3L)).thenReturn(pic);

        // "高清" already exists in DB; "艺术" is in the whitelist but is new — falls in createdNewTags.
        when(aliYunAiApi.chatWithVision(any(), any()))
                .thenReturn(aiResp("{\"introduction\":\"日落海景\",\"tags\":[\"高清\",\"艺术\"]}"));
        when(tagService.existsByName("高清")).thenReturn(true);
        when(tagService.existsByName("艺术")).thenReturn(false);

        AutoFillResponse resp = sut.autoFill(req(3L), admin());

        assertThat(resp.getIntroduction()).isEqualTo("日落海景");
        assertThat(resp.getTags()).containsExactly("高清", "艺术");
        assertThat(resp.getCreatedNewTags()).containsExactly("艺术");
        verify(tagService).save(any());
    }
}
