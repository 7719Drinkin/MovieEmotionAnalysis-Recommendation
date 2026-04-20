package com.drinkindev.moviedataanalysis.module.user.mapper;

import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountAuthProjection;
import org.apache.ibatis.annotations.Param;

public interface UserAccountMapper {

    UserAccountProjection selectCurrentUser(@Param("userId") Long userId);

    UserAccountAuthProjection selectAuthUserByAccount(@Param("account") String account);

    long countByUniqueFields(
            @Param("username") String username,
            @Param("email") String email,
            @Param("phone") String phone);

    int insertAccount(
            @Param("userId") Long userId,
            @Param("username") String username,
            @Param("passwordHash") String passwordHash,
            @Param("email") String email,
            @Param("phone") String phone,
            @Param("roleCode") String roleCode,
            @Param("status") String status);

    int insertProfile(
            @Param("userId") Long userId,
            @Param("nickname") String nickname);

    int updateLastLoginAt(@Param("userId") Long userId);
}
