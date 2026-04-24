package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.GenreUpsertRequest;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import java.util.List;

public interface GenreAdminService {

    List<GenreVO> listGenres();

    IdVO createGenre(GenreUpsertRequest request);

    void updateGenre(Long genreId, GenreUpsertRequest request);

    void deleteGenre(Long genreId);

    void refreshGenreCache();
}

