package com.drinkindev.moviedataanalysis.module.community.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCommentUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.TopicUpdateRequest;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCardVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicCommentVO;
import com.drinkindev.moviedataanalysis.module.community.vo.TopicDetailVO;

public interface TopicService {

    PageResponse<TopicCardVO> pageTopics(Long pageNo, Long pageSize);

    IdVO createTopic(TopicCreateRequest request);

    TopicDetailVO getTopicDetail(Long topicId);

    void updateTopic(Long topicId, TopicUpdateRequest request);

    void deleteTopic(Long topicId);

    PageResponse<TopicCommentVO> pageComments(Long topicId, Long pageNo, Long pageSize);

    IdVO createComment(Long topicId, TopicCommentCreateRequest request);

    void updateComment(Long topicId, Long commentId, TopicCommentUpdateRequest request);

    void deleteComment(Long topicId, Long commentId);

    void likeTopic(Long topicId);

    void unlikeTopic(Long topicId);

    void favoriteTopic(Long topicId);

    void unfavoriteTopic(Long topicId);

    void likeComment(Long topicId, Long commentId);

    void unlikeComment(Long topicId, Long commentId);
}
