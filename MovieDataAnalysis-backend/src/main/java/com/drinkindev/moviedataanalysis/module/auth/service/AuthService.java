package com.drinkindev.moviedataanalysis.module.auth.service;

import com.drinkindev.moviedataanalysis.module.auth.dto.LoginRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.LogoutRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RefreshTokenRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RegisterRequest;
import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.LoginResponseVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.TokenPairVO;

public interface AuthService {

    AuthUserVO register(RegisterRequest request);

    LoginResponseVO login(LoginRequest request);

    TokenPairVO refresh(RefreshTokenRequest request);

    void logout(LogoutRequest request);
}
