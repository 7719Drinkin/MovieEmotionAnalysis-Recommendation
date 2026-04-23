package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserRoleChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserStatusChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserBehaviorVO;

public interface UserAdminService {

    PageResponse<UserAdminVO> pageUsers(
            String keyword,
            String status,
            String roleCode,
            Long pageNo,
            Long pageSize);

    UserAdminDetailVO getUserDetail(Long userId);

    void enableUser(Long userId, UserStatusChangeRequest request);

    void disableUser(Long userId, UserStatusChangeRequest request);

    void changeUserRole(Long userId, UserRoleChangeRequest request);

    PageResponse<UserBehaviorVO> pageUserBehaviors(
            Long userId,
            String behaviorType,
            String targetType,
            Long pageNo,
            Long pageSize);
}
