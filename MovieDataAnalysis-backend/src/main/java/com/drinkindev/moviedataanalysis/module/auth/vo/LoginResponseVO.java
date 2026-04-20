package com.drinkindev.moviedataanalysis.module.auth.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginResponseVO {

    private TokenPairVO tokenPair;

    private AuthUserVO user;
}
