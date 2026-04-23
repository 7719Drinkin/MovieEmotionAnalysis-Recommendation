package com.drinkindev.moviedataanalysis.module.admin.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserBehaviorProjection {

    private Long behaviorId;

    private Long userId;

    private String username;

    private String nickname;

    private String behaviorType;

    private String targetType;

    private Long targetId;

    private String traceId;

    private String extraJson;

    private String createdAt;
}
