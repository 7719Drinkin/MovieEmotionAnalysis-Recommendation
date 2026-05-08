package com.drinkindev.moviedataanalysis.common.enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    SUCCESS("SUCCESS", "success", HttpStatus.OK),
    COMMON_001("COMMON_001", "请求参数不合法", HttpStatus.BAD_REQUEST),
    COMMON_002("COMMON_002", "请求体格式错误", HttpStatus.BAD_REQUEST),
    COMMON_003("COMMON_003", "重复提交请求", HttpStatus.CONFLICT),
    AUTH_001("AUTH_001", "未登录或令牌失效", HttpStatus.UNAUTHORIZED),
    AUTH_002("AUTH_002", "无权访问当前资源", HttpStatus.FORBIDDEN),
    USER_001("USER_001", "用户不存在或不可用", HttpStatus.UNAUTHORIZED),
    USER_002("USER_002", "用户不存在", HttpStatus.NOT_FOUND),
    SOURCE_001("SOURCE_001", "数据源不存在", HttpStatus.NOT_FOUND),
    SOURCE_002("SOURCE_002", "数据源不可用", HttpStatus.CONFLICT),
    SOURCE_003("SOURCE_003", "数据源配置缺失", HttpStatus.CONFLICT),
    TASK_001("TASK_001", "任务不存在", HttpStatus.NOT_FOUND),
    TASK_002("TASK_002", "当前状态不允许该操作", HttpStatus.CONFLICT),
    TASK_003("TASK_003", "存在运行中互斥任务", HttpStatus.CONFLICT),
    TASK_004("TASK_004", "运行实例不匹配", HttpStatus.CONFLICT),
    TASK_005("TASK_005", "回调签名非法", HttpStatus.FORBIDDEN),
    TASK_006("TASK_006", "回调重复提交", HttpStatus.CONFLICT),
    MOVIE_001("MOVIE_001", "电影不存在", HttpStatus.NOT_FOUND),
    GENRE_001("GENRE_001", "类型不存在", HttpStatus.NOT_FOUND),
    TAG_001("TAG_001", "标签不存在", HttpStatus.NOT_FOUND),
    REVIEW_001("REVIEW_001", "评论不存在", HttpStatus.NOT_FOUND),
    TOPIC_001("TOPIC_001", "topic not found", HttpStatus.NOT_FOUND),
    TOPIC_COMMENT_001("TOPIC_COMMENT_001", "topic comment not found", HttpStatus.NOT_FOUND),
    FILE_001("FILE_001", "上传文件不合法", HttpStatus.BAD_REQUEST),
    FILE_002("FILE_002", "文件不存在", HttpStatus.NOT_FOUND),
    FILE_003("FILE_003", "文件存储失败", HttpStatus.INTERNAL_SERVER_ERROR),
    INTEGRATION_001("INTEGRATION_001", "TMDb 请求失败", HttpStatus.BAD_GATEWAY),
    INTEGRATION_002("INTEGRATION_002", "Python ETL 服务不可用", HttpStatus.BAD_GATEWAY),
    INTEGRATION_003("INTEGRATION_003", "Redis 服务不可用", HttpStatus.BAD_GATEWAY),
    SYSTEM_001("SYSTEM_001", "系统内部异常", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
