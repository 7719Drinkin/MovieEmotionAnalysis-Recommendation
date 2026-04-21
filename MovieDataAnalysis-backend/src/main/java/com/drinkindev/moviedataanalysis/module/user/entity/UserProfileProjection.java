package com.drinkindev.moviedataanalysis.module.user.entity;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserProfileProjection {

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
}
