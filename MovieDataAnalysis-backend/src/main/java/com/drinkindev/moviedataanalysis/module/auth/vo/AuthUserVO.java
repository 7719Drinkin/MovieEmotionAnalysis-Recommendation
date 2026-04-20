package com.drinkindev.moviedataanalysis.module.auth.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthUserVO {

    private Long userId;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String roleCode;

    private String status;
}
