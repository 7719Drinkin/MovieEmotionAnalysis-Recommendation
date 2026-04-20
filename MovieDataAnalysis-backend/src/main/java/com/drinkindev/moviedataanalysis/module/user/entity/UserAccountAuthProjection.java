package com.drinkindev.moviedataanalysis.module.user.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserAccountAuthProjection extends UserAccountProjection {

    private String passwordHash;

    private String email;

    private String phone;
}
