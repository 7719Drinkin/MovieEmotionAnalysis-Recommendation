package com.drinkindev.moviedataanalysis.module.auth.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final CurrentUserService currentUserService;

    @GetMapping("/me")
    public ApiResponse<AuthUserVO> getCurrentUser() {
        return ApiResponse.success(currentUserService.getCurrentUser());
    }
}
