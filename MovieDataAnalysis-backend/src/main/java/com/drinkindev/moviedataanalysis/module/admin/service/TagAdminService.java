package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.TagUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.TagVO;
import java.util.List;

public interface TagAdminService {

    List<TagVO> listTags(String tagType);

    IdVO createTag(TagUpsertRequest request);

    void updateTag(Long tagId, TagUpsertRequest request);

    void deleteTag(Long tagId);
}

