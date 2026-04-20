package com.drinkindev.moviedataanalysis.module.auth.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.auth.dto.LoginRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.LogoutRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RefreshTokenRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RegisterRequest;
import com.drinkindev.moviedataanalysis.module.auth.service.AuthService;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.LoginResponseVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.TokenPairVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    @PostMapping("/register")
    public ApiResponse<AuthUserVO> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponseVO> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenPairVO> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody(required = false) LogoutRequest request) {
        authService.logout(request);
        return ApiResponse.success();
    }

    @GetMapping("/me")
    public ApiResponse<AuthUserVO> getCurrentUser() {
        return ApiResponse.success(currentUserService.getCurrentUser());
    }
}
