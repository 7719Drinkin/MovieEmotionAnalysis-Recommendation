package com.drinkindev.moviedataanalysis.module.community.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.config.properties.FileStorageProperties;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicCommentMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicCommentProjection;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicPostMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicProjection;
import com.drinkindev.moviedataanalysis.module.community.mapper.TopicMapper;
import com.drinkindev.moviedataanalysis.module.community.service.TopicService;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCardVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCommentVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicDetailVO;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TopicServiceImpl implements TopicService {

    private static final String AUDIT_PENDING = "PENDING";
    private static final String AUDIT_APPROVED = "APPROVED";
    private static final String TARGET_TOPIC = "TOPIC";
    private static final String TARGET_TOPIC_COMMENT = "TOPIC_COMMENT";
    private static final String BEHAVIOR_CREATE_TOPIC = "CREATE_TOPIC";
    private static final String BEHAVIOR_UPDATE_TOPIC = "UPDATE_TOPIC";
    private static final String BEHAVIOR_DELETE_TOPIC = "DELETE_TOPIC";
    private static final String BEHAVIOR_CREATE_TOPIC_COMMENT = "CREATE_TOPIC_COMMENT";
    private static final String BEHAVIOR_UPDATE_TOPIC_COMMENT = "UPDATE_TOPIC_COMMENT";
    private static final String BEHAVIOR_DELETE_TOPIC_COMMENT = "DELETE_TOPIC_COMMENT";
    private static final String BEHAVIOR_LIKE_TOPIC = "LIKE_TOPIC";
    private static final String BEHAVIOR_UNLIKE_TOPIC = "UNLIKE_TOPIC";
    private static final String BEHAVIOR_FAVORITE_TOPIC = "FAVORITE_TOPIC";
    private static final String BEHAVIOR_UNFAVORITE_TOPIC = "UNFAVORITE_TOPIC";
    private static final String BEHAVIOR_LIKE_TOPIC_COMMENT = "LIKE_TOPIC_COMMENT";
    private static final String BEHAVIOR_UNLIKE_TOPIC_COMMENT = "UNLIKE_TOPIC_COMMENT";
    private static final int MAX_TOPIC_IMAGE_COUNT = 9;

    private final TopicMapper topicMapper;
    private final CurrentUserService currentUserService;
    private final IdGenerator idGenerator;
    private final FileStorageProperties fileStorageProperties;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopicCardVO> pageTopics(Long pageNo, Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        Long currentUserId = currentUserService.currentUserIdOrNull();
        long total = topicMapper.countApprovedOpenTopics();
        var records = topicMapper
                .selectApprovedOpenTopics(currentUserId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toCardVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public IdVO createTopic(TopicCreateRequest request) {
        long userId = currentUserService.requireCurrentUserId();
        Long topicId = idGenerator.nextId();
        topicMapper.insertTopic(
                topicId,
                userId,
                normalizeTitle(request == null ? null : request.title()),
                normalizeContent(request == null ? null : request.content(), 5000),
                AUDIT_PENDING);
        List<TopicPostMediaInsertRow> mediaRows = topicMediaRows(topicId, request == null ? null : request.imageUrls());
        if (!mediaRows.isEmpty()) {
            topicMapper.insertTopicMedia(mediaRows);
        }
        insertBehaviorLog(userId, BEHAVIOR_CREATE_TOPIC, TARGET_TOPIC, topicId, null);
        return new IdVO(topicId);
    }

    @Override
    @Transactional(readOnly = true)
    public TopicDetailVO getTopicDetail(Long topicId) {
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        TopicProjection topic = topicMapper.selectApprovedOpenTopicDetail(
                normalizedTopicId,
                currentUserService.currentUserIdOrNull());
        if (topic == null) {
            throw new BusinessException(ErrorCode.TOPIC_001);
        }
        return toDetailVO(topic);
    }

    @Override
    @Transactional
    public void updateTopic(Long topicId, TopicUpdateRequest request) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        if (topicMapper.countOwnedOpenTopic(normalizedTopicId, userId) == 0) {
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        topicMapper.updateTopic(
                normalizedTopicId,
                userId,
                normalizeTitle(request == null ? null : request.title()),
                normalizeContent(request == null ? null : request.content(), 5000),
                AUDIT_PENDING);
        topicMapper.deleteTopicMedia(normalizedTopicId);
        List<TopicPostMediaInsertRow> mediaRows = topicMediaRows(
                normalizedTopicId,
                request == null ? null : request.imageUrls());
        if (!mediaRows.isEmpty()) {
            topicMapper.insertTopicMedia(mediaRows);
        }
        insertBehaviorLog(userId, BEHAVIOR_UPDATE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
    }

    @Override
    @Transactional
    public void deleteTopic(Long topicId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        int updated = topicMapper.deleteTopic(normalizedTopicId, userId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        insertBehaviorLog(userId, BEHAVIOR_DELETE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopicCommentVO> pageComments(Long topicId, Long pageNo, Long pageSize) {
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = topicMapper.countApprovedComments(normalizedTopicId);
        Long currentUserId = currentUserService.currentUserIdOrNull();
        var records = topicMapper
                .selectApprovedComments(normalizedTopicId, currentUserId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toCommentVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public IdVO createComment(Long topicId, TopicCommentCreateRequest request) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        Long parentCommentId = request == null ? null : request.parentCommentId();
        if (parentCommentId != null) {
            parentCommentId = normalizeId(parentCommentId, "parentCommentId");
            if (topicMapper.countApprovedTopicComment(normalizedTopicId, parentCommentId) == 0) {
                throw new BusinessException(ErrorCode.TOPIC_COMMENT_001, "parent comment not found");
            }
        }
        Long commentId = idGenerator.nextId();
        topicMapper.insertComment(
                commentId,
                normalizedTopicId,
                parentCommentId,
                userId,
                normalizeContent(request == null ? null : request.content(), 1000),
                AUDIT_PENDING);
        List<TopicCommentMediaInsertRow> mediaRows = commentMediaRows(
                commentId,
                request == null ? null : request.imageUrls());
        if (!mediaRows.isEmpty()) {
            topicMapper.insertCommentMedia(mediaRows);
        }
        insertBehaviorLog(userId, BEHAVIOR_CREATE_TOPIC_COMMENT, TARGET_TOPIC, normalizedTopicId,
                "{\"commentId\":" + commentId + "}");
        return new IdVO(commentId);
    }

    @Override
    @Transactional
    public void updateComment(Long topicId, Long commentId, TopicCommentUpdateRequest request) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        Long normalizedCommentId = normalizeId(commentId, "commentId");
        if (topicMapper.countOwnedComment(normalizedTopicId, normalizedCommentId, userId) == 0) {
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        String beforeAuditStatus = topicMapper.selectCommentAuditStatus(normalizedTopicId, normalizedCommentId);
        topicMapper.updateComment(
                normalizedCommentId,
                normalizedTopicId,
                userId,
                normalizeContent(request == null ? null : request.content(), 1000),
                AUDIT_PENDING);
        if (AUDIT_APPROVED.equals(beforeAuditStatus)) {
            topicMapper.decrementTopicCommentCount(normalizedTopicId);
        }
        topicMapper.deleteCommentMedia(normalizedCommentId);
        List<TopicCommentMediaInsertRow> mediaRows = commentMediaRows(
                normalizedCommentId,
                request == null ? null : request.imageUrls());
        if (!mediaRows.isEmpty()) {
            topicMapper.insertCommentMedia(mediaRows);
        }
        insertBehaviorLog(userId, BEHAVIOR_UPDATE_TOPIC_COMMENT, TARGET_TOPIC_COMMENT, normalizedCommentId, null);
    }

    @Override
    @Transactional
    public void deleteComment(Long topicId, Long commentId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        Long normalizedCommentId = normalizeId(commentId, "commentId");
        String auditStatus = topicMapper.selectCommentAuditStatus(normalizedTopicId, normalizedCommentId);
        int updated = topicMapper.deleteComment(normalizedCommentId, normalizedTopicId, userId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        if (AUDIT_APPROVED.equals(auditStatus)) {
            topicMapper.decrementTopicCommentCount(normalizedTopicId);
        }
        insertBehaviorLog(userId, BEHAVIOR_DELETE_TOPIC_COMMENT, TARGET_TOPIC_COMMENT, normalizedCommentId, null);
    }

    @Override
    @Transactional
    public void likeTopic(Long topicId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        int inserted = topicMapper.insertTopicLike(idGenerator.nextId(), normalizedTopicId, userId);
        if (inserted > 0) {
            topicMapper.incrementTopicLikeCount(normalizedTopicId);
            insertBehaviorLog(userId, BEHAVIOR_LIKE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
        }
    }

    @Override
    @Transactional
    public void unlikeTopic(Long topicId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        int deleted = topicMapper.deleteTopicLike(normalizedTopicId, userId);
        if (deleted > 0) {
            topicMapper.decrementTopicLikeCount(normalizedTopicId);
            insertBehaviorLog(userId, BEHAVIOR_UNLIKE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
        }
    }

    @Override
    @Transactional
    public void favoriteTopic(Long topicId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        int inserted = topicMapper.insertTopicFavorite(idGenerator.nextId(), normalizedTopicId, userId);
        if (inserted > 0) {
            topicMapper.incrementTopicFavoriteCount(normalizedTopicId);
            insertBehaviorLog(userId, BEHAVIOR_FAVORITE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
        }
    }

    @Override
    @Transactional
    public void unfavoriteTopic(Long topicId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        requireApprovedOpenTopic(normalizedTopicId);
        int deleted = topicMapper.deleteTopicFavorite(normalizedTopicId, userId);
        if (deleted > 0) {
            topicMapper.decrementTopicFavoriteCount(normalizedTopicId);
            insertBehaviorLog(userId, BEHAVIOR_UNFAVORITE_TOPIC, TARGET_TOPIC, normalizedTopicId, null);
        }
    }

    @Override
    @Transactional
    public void likeComment(Long topicId, Long commentId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        Long normalizedCommentId = normalizeId(commentId, "commentId");
        requireApprovedOpenTopic(normalizedTopicId);
        requireApprovedComment(normalizedTopicId, normalizedCommentId);
        int inserted = topicMapper.insertCommentLike(idGenerator.nextId(), normalizedCommentId, userId);
        if (inserted > 0) {
            topicMapper.incrementCommentLikeCount(normalizedCommentId);
            insertBehaviorLog(userId, BEHAVIOR_LIKE_TOPIC_COMMENT, TARGET_TOPIC_COMMENT, normalizedCommentId, null);
        }
    }

    @Override
    @Transactional
    public void unlikeComment(Long topicId, Long commentId) {
        long userId = currentUserService.requireCurrentUserId();
        Long normalizedTopicId = normalizeId(topicId, "topicId");
        Long normalizedCommentId = normalizeId(commentId, "commentId");
        requireApprovedOpenTopic(normalizedTopicId);
        requireApprovedComment(normalizedTopicId, normalizedCommentId);
        int deleted = topicMapper.deleteCommentLike(normalizedCommentId, userId);
        if (deleted > 0) {
            topicMapper.decrementCommentLikeCount(normalizedCommentId);
            insertBehaviorLog(userId, BEHAVIOR_UNLIKE_TOPIC_COMMENT, TARGET_TOPIC_COMMENT, normalizedCommentId, null);
        }
    }

    private TopicCardVO toCardVO(TopicProjection projection) {
        return TopicCardVO.builder()
                .topicId(projection.getTopicId())
                .userId(projection.getUserId())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .title(projection.getTitle())
                .summary(summary(projection.getContent()))
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .likeCount(nullToZero(projection.getLikeCount()))
                .commentCount(nullToZero(projection.getCommentCount()))
                .favoriteCount(nullToZero(projection.getFavoriteCount()))
                .likedByCurrentUser(Boolean.TRUE.equals(projection.getLikedByCurrentUser()))
                .favoritedByCurrentUser(Boolean.TRUE.equals(projection.getFavoritedByCurrentUser()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private TopicDetailVO toDetailVO(TopicProjection projection) {
        return TopicDetailVO.builder()
                .topicId(projection.getTopicId())
                .userId(projection.getUserId())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .title(projection.getTitle())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .likeCount(nullToZero(projection.getLikeCount()))
                .commentCount(nullToZero(projection.getCommentCount()))
                .favoriteCount(nullToZero(projection.getFavoriteCount()))
                .likedByCurrentUser(Boolean.TRUE.equals(projection.getLikedByCurrentUser()))
                .favoritedByCurrentUser(Boolean.TRUE.equals(projection.getFavoritedByCurrentUser()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private TopicCommentVO toCommentVO(TopicCommentProjection projection) {
        return TopicCommentVO.builder()
                .commentId(projection.getCommentId())
                .topicId(projection.getTopicId())
                .parentCommentId(projection.getParentCommentId())
                .userId(projection.getUserId())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .likeCount(nullToZero(projection.getLikeCount()))
                .likedByCurrentUser(Boolean.TRUE.equals(projection.getLikedByCurrentUser()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private void requireApprovedOpenTopic(Long topicId) {
        if (topicMapper.countApprovedOpenTopic(topicId) == 0) {
            throw new BusinessException(ErrorCode.TOPIC_001);
        }
    }

    private void requireApprovedComment(Long topicId, Long commentId) {
        if (topicMapper.countApprovedTopicComment(topicId, commentId) == 0) {
            throw new BusinessException(ErrorCode.TOPIC_COMMENT_001);
        }
    }

    private Long normalizeId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
        }
        return id;
    }

    private String normalizeTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "title required");
        }
        String normalized = title.trim();
        if (normalized.length() < 2 || normalized.length() > 120) {
            throw new BusinessException(ErrorCode.COMMON_001, "title length invalid");
        }
        return normalized;
    }

    private String normalizeContent(String content, int maxLength) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "content required");
        }
        String normalized = content.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.COMMON_001, "content length invalid");
        }
        return normalized;
    }

    private String summary(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 120 ? normalized : normalized.substring(0, 120);
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    private List<TopicPostMediaInsertRow> topicMediaRows(Long topicId, List<String> imageUrls) {
        List<String> normalizedUrls = normalizeImageUrls(imageUrls, "话题图片");
        return IntStream.range(0, normalizedUrls.size())
                .mapToObj(index -> new TopicPostMediaInsertRow(
                        idGenerator.nextId(),
                        topicId,
                        normalizedUrls.get(index),
                        index + 1))
                .toList();
    }

    private List<TopicCommentMediaInsertRow> commentMediaRows(Long commentId, List<String> imageUrls) {
        List<String> normalizedUrls = normalizeImageUrls(imageUrls, "回复图片");
        return IntStream.range(0, normalizedUrls.size())
                .mapToObj(index -> new TopicCommentMediaInsertRow(
                        idGenerator.nextId(),
                        commentId,
                        normalizedUrls.get(index),
                        index + 1))
                .toList();
    }

    private List<String> normalizeImageUrls(List<String> imageUrls, String label) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return List.of();
        }
        List<String> normalizedUrls = imageUrls.stream()
                .map(url -> normalizeImageUrl(url, label))
                .filter(url -> !url.isBlank())
                .distinct()
                .toList();
        if (normalizedUrls.size() > MAX_TOPIC_IMAGE_COUNT) {
            throw new BusinessException(ErrorCode.COMMON_001, label + "数量不能超过 9 张");
        }
        return normalizedUrls;
    }

    private String normalizeImageUrl(String url, String label) {
        if (url == null || url.isBlank()) {
            return "";
        }
        String normalized = url.trim();
        if (normalized.length() > 512) {
            throw new BusinessException(ErrorCode.COMMON_001, label + " URL 长度不能超过 512");
        }
        if (!normalized.startsWith(trustedImagePrefix())) {
            throw new BusinessException(ErrorCode.COMMON_001, label + "必须来自系统上传接口");
        }
        return normalized;
    }

    private String trustedImagePrefix() {
        String prefix = fileStorageProperties.getPublicUrlPrefix();
        if (prefix == null || prefix.isBlank()) {
            prefix = "/api/v1/files";
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix + "/images/";
    }

    private List<String> splitImageUrls(String imageUrlsCsv) {
        if (imageUrlsCsv == null || imageUrlsCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(imageUrlsCsv.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private void insertBehaviorLog(Long userId, String behaviorType, String targetType, Long targetId, String extraJson) {
        topicMapper.insertBehaviorLog(
                idGenerator.nextId(),
                userId,
                behaviorType,
                targetType,
                targetId,
                TraceIdContext.getTraceId(),
                extraJson);
    }
}
