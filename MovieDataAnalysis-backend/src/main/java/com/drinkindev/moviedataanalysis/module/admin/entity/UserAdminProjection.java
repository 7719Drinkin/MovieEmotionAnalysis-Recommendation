package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserAdminProjection {

    private Long userId;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String bio;

    private String gender;

    private LocalDate birthday;

    private String email;

    private String phone;

    private String roleCode;

    private String status;

    private String favoriteGenresJson;

    private Long reviewCount;

    private Long ratingCount;

    private Long favoriteCount;

    private Long topicCount;

    private Long behaviorCount;

    private String lastLoginAt;

    private String createdAt;

    private String updatedAt;
}
