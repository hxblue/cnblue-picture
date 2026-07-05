package com.yupi.yupicturebackend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.yupi.yupicturebackend.mapper.TagMapper;
import com.yupi.yupicturebackend.service.impl.TagServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TagServiceImplInternalCreateTest {

    @Mock
    private TagMapper tagMapper;

    @InjectMocks
    private TagServiceImpl tagService;

    @Test
    void existsByName_withBlank_returnsFalse() {
        assertThat(tagService.existsByName(null)).isFalse();
        assertThat(tagService.existsByName("")).isFalse();
    }
}
