package com.drinkindev.moviedataanalysis.module.auth.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import com.drinkindev.moviedataanalysis.module.user.mapper.UserAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CurrentUserServiceImpl implements CurrentUserService {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final CurrentUserContext currentUserContext;
    private final UserAccountMapper userAccountMapper;

    @Override
    @Transactional
    public Long requireCurrentUserId() {
        long userId = currentUserContext.currentUserIdOrDevDefault();
        UserAccountProjection user = loadOrCreateDevUser(userId);
        if (!STATUS_ACTIVE.equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_001);
        }
        return userId;
    }

    @Override
    public Long currentUserIdOrNull() {
        return currentUserContext.currentUserId().orElse(null);
    }

    @Override
    @Transactional
    public AuthUserVO getCurrentUser() {
        return toVO(loadOrCreateDevUser(currentUserContext.currentUserIdOrDevDefault()));
    }

    private UserAccountProjection loadOrCreateDevUser(long userId) {
        UserAccountProjection user = userAccountMapper.selectCurrentUser(userId);
        if (user != null) {
            return user;
        }
        if (userId != CurrentUserContext.DEV_USER_ID) {
            throw new BusinessException(ErrorCode.USER_001);
        }

        userAccountMapper.insertDevAccount(userId);
        userAccountMapper.insertDevProfile(userId);
        user = userAccountMapper.selectCurrentUser(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_001);
        }
        return user;
    }

    private AuthUserVO toVO(UserAccountProjection projection) {
        return AuthUserVO.builder()
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .roleCode(projection.getRoleCode())
                .status(projection.getStatus())
                .build();
    }
}
