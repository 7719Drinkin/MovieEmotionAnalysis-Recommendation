package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserRoleChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserStatusChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.UserAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserBehaviorVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/users")
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
    public ApiResponse<PageResponse<UserAdminVO>> pageUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(userAdminService.pageUsers(keyword, status, roleCode, pageNo, pageSize));
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserAdminDetailVO> getUserDetail(@PathVariable Long userId) {
        return ApiResponse.success(userAdminService.getUserDetail(userId));
    }

    @PostMapping("/{userId}/enable")
    public ApiResponse<Void> enableUser(
            @PathVariable Long userId,
            @Valid @RequestBody(required = false) UserStatusChangeRequest request) {
        userAdminService.enableUser(userId, request);
        return ApiResponse.success();
    }

    @PostMapping("/{userId}/disable")
    public ApiResponse<Void> disableUser(
            @PathVariable Long userId,
            @Valid @RequestBody(required = false) UserStatusChangeRequest request) {
        userAdminService.disableUser(userId, request);
        return ApiResponse.success();
    }

    @PostMapping("/{userId}/role")
    public ApiResponse<Void> changeUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody UserRoleChangeRequest request) {
        userAdminService.changeUserRole(userId, request);
        return ApiResponse.success();
    }

    @GetMapping("/{userId}/behaviors")
    public ApiResponse<PageResponse<UserBehaviorVO>> pageUserBehaviors(
            @PathVariable Long userId,
            @RequestParam(required = false) String behaviorType,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(userAdminService.pageUserBehaviors(
                userId, behaviorType, targetType, pageNo, pageSize));
    }
}
