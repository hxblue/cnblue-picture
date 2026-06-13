package com.yupi.yupicturebackend.controller;


import com.yupi.yupicturebackend.common.BaseResponse;
import com.yupi.yupicturebackend.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/hello")
@RestController
public class hello {

    @GetMapping
    public BaseResponse<String> hello() {
        return ResultUtils.success("ok");
    }
}
