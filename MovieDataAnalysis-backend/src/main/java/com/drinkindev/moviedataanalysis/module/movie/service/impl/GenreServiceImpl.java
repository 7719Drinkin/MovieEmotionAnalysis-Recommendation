package com.drinkindev.moviedataanalysis.module.movie.service.impl;

import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.movie.entity.GenreEntity;
import com.drinkindev.moviedataanalysis.module.movie.mapper.GenreMapper;
import com.drinkindev.moviedataanalysis.module.movie.service.GenreService;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GenreServiceImpl implements GenreService {

    private final GenreMapper genreMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public List<GenreVO> listEnabledGenres() {
        String cacheKey = RedisKeys.dictGenre();

        @SuppressWarnings("unchecked")
        List<GenreVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<GenreVO> genres = genreMapper.selectEnabledGenres().stream()
                .map(this::toVO)
                .toList();
        cacheClient.put(cacheKey, genres, CacheTtlConstants.DICTIONARY);
        return genres;
    }

    @Override
    @Transactional(readOnly = true)
    public void refreshGenreCache() {
        cacheClient.put(RedisKeys.dictGenre(), genreMapper.selectEnabledGenres().stream()
                .map(this::toVO)
                .toList(), CacheTtlConstants.DICTIONARY);
    }

    private GenreVO toVO(GenreEntity entity) {
        return GenreVO.builder()
                .genreId(entity.getId())
                .name(entity.getName())
                .parentId(entity.getParentId())
                .sortNo(entity.getSortNo())
                .build();
    }
}
