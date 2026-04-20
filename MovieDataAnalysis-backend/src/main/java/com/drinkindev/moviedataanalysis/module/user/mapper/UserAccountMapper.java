package com.drinkindev.moviedataanalysis.module.user.mapper;

import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import org.apache.ibatis.annotations.Param;

public interface UserAccountMapper {

    UserAccountProjection selectCurrentUser(@Param("userId") Long userId);

    int insertDevAccount(@Param("userId") Long userId);

    int insertDevProfile(@Param("userId") Long userId);
}
