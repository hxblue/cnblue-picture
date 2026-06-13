package com.yupi.cnbluepicture.interfaces.controller;


import com.yupi.cnbluepicture.infrastructure.common.BaseResponse;
import com.yupi.cnbluepicture.infrastructure.common.ResultUtils;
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
