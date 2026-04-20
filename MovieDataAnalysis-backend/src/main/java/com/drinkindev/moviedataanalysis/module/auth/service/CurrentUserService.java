package com.drinkindev.moviedataanalysis.module.auth.service;

import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;

public interface CurrentUserService {

    Long requireCurrentUserId();

    Long currentUserIdOrNull();

    AuthUserVO getCurrentUser();
}
