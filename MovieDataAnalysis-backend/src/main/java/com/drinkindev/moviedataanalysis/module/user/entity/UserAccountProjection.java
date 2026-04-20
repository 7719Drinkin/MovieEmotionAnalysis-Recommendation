package com.drinkindev.moviedataanalysis.module.user.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserAccountProjection {

    private Long userId;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String roleCode;

    private String status;
}
