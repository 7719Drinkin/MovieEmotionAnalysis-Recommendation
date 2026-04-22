package com.drinkindev.moviedataanalysis.module.community.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicCommentProjection;
import com.drinkindev.moviedataanalysis.module.community.entity.TopicProjection;
import com.drinkindev.moviedataanalysis.module.community.mapper.TopicMapper;
import com.drinkindev.moviedataanalysis.module.community.service.TopicService;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCardVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCommentVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicDetailVO;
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

    private final TopicMapper topicMapper;
    private final CurrentUserService currentUserService;
    private final IdGenerator idGenerator;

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
            throw new BusinessException(ErrorCode.REVIEW_001, "topic not found");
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
        var records = topicMapper
                .selectApprovedComments(normalizedTopicId, pageRequest.offset(), pageRequest.pageSize())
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
                throw new BusinessException(ErrorCode.REVIEW_001, "parent comment not found");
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
        topicMapper.updateComment(
                normalizedCommentId,
                normalizedTopicId,
                userId,
                normalizeContent(request == null ? null : request.content(), 1000),
                AUDIT_PENDING);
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

    private TopicCardVO toCardVO(TopicProjection projection) {
        return TopicCardVO.builder()
                .topicId(projection.getTopicId())
                .userId(projection.getUserId())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .title(projection.getTitle())
                .summary(summary(projection.getContent()))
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
                .likeCount(nullToZero(projection.getLikeCount()))
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private void requireApprovedOpenTopic(Long topicId) {
        if (topicMapper.countApprovedOpenTopic(topicId) == 0) {
            throw new BusinessException(ErrorCode.REVIEW_001, "topic not found");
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
