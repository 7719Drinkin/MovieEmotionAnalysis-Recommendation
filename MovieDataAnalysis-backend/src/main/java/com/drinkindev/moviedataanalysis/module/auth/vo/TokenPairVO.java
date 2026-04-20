package com.drinkindev.moviedataanalysis.module.auth.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TokenPairVO {

    private String accessToken;

    private String refreshToken;

    private String tokenType;

    private Long expiresIn;
}
