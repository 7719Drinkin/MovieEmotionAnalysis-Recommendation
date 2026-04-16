-- Development seed data for local bootstrap.
-- Run after 001_init_schema.sql.

INSERT INTO data_source_config (
    id,
    source_name,
    source_type,
    base_url,
    auth_mode,
    default_language,
    default_region,
    sync_config_json,
    status,
    created_at,
    updated_at
) VALUES (
    1,
    'TMDb API',
    'TMDB',
    'https://api.themoviedb.org/3',
    'BEARER_AND_API_KEY',
    'zh-CN',
    'CN',
    JSON_OBJECT(
        'defaultLanguage', 'zh-CN',
        'defaultRegion', 'CN',
        'seedEndpoints', JSON_ARRAY('movie/popular', 'movie/top_rated', 'movie/now_playing', 'movie/upcoming', 'discover/movie'),
        'pageLimit', 20,
        'detailConcurrency', 4,
        'includeCredits', true,
        'includeImages', true,
        'includeKeywords', true,
        'includePersonProfile', true,
        'imageLanguage', 'zh-CN,null'
    ),
    'ENABLED',
    NOW(),
    NOW()
) 
ON DUPLICATE KEY UPDATE
    source_name = VALUES(source_name),
    source_type = VALUES(source_type),
    base_url = VALUES(base_url),
    auth_mode = VALUES(auth_mode),
    default_language = VALUES(default_language),
    default_region = VALUES(default_region),
    sync_config_json = VALUES(sync_config_json),
    status = VALUES(status),
    updated_at = NOW();
