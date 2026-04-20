-- Development seed data for local bootstrap.
-- Run after 001_init_schema.sql.
-- The script is idempotent. Local user/review/like/behavior IDs use the 900000000000000000 range;
-- movie and genre samples reuse TMDb IDs.

SET NAMES utf8mb4;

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

INSERT INTO user_account (
    id,
    username,
    password_hash,
    email,
    phone,
    role_code,
    status,
    last_login_at,
    created_at,
    updated_at
) VALUES
    (1, 'dev_user', '$2b$10$kmi9LOCWTRWb.zAIKvZL6ucTtmGhUsxhvDOdx2R7JUnXGTjvc7ub.', NULL, NULL, 'USER', 'ACTIVE', NOW(), NOW(), NOW()),
    (900000000000000001, 'seed_alice', '$2b$10$kmi9LOCWTRWb.zAIKvZL6ucTtmGhUsxhvDOdx2R7JUnXGTjvc7ub.', NULL, NULL, 'USER', 'ACTIVE', NOW(), NOW(), NOW()),
    (900000000000000002, 'seed_bob', '$2b$10$kmi9LOCWTRWb.zAIKvZL6ucTtmGhUsxhvDOdx2R7JUnXGTjvc7ub.', NULL, NULL, 'USER', 'ACTIVE', NOW(), NOW(), NOW()),
    (900000000000000003, 'seed_admin', '$2b$10$hjeVD8M3N3ncYqFZi4g3s.l3bvKF0537Wcj9qYr/6XBzWyPhIlhDq', NULL, NULL, 'ADMIN', 'ACTIVE', NOW(), NOW(), NOW())
ON DUPLICATE KEY UPDATE
    password_hash = VALUES(password_hash),
    role_code = VALUES(role_code),
    status = VALUES(status),
    last_login_at = VALUES(last_login_at),
    updated_at = NOW();

INSERT INTO user_profile (
    user_id,
    nickname,
    avatar_url,
    bio,
    gender,
    birthday,
    favorite_genres_json,
    created_at,
    updated_at
) VALUES
    (1, '开发用户', NULL, '本地开发期默认用户', NULL, NULL, JSON_ARRAY(18, 878, 16), NOW(), NOW()),
    (900000000000000001, '观影者 Alice', NULL, '偏爱剧情与科幻片', 'FEMALE', '1998-05-12', JSON_ARRAY(18, 878), NOW(), NOW()),
    (900000000000000002, '影评人 Bob', NULL, '关注叙事节奏和表演细节', 'MALE', '1995-09-23', JSON_ARRAY(80, 53, 35), NOW(), NOW()),
    (900000000000000003, '种子管理员', NULL, '本地开发管理员账号', NULL, NULL, JSON_ARRAY(28, 16), NOW(), NOW())
ON DUPLICATE KEY UPDATE
    nickname = VALUES(nickname),
    avatar_url = VALUES(avatar_url),
    bio = VALUES(bio),
    gender = VALUES(gender),
    birthday = VALUES(birthday),
    favorite_genres_json = VALUES(favorite_genres_json),
    updated_at = NOW();

INSERT INTO genre (
    id,
    name,
    parent_id,
    status,
    sort_no,
    created_at,
    updated_at
) VALUES
    (16, '动画', NULL, 'ENABLED', 1, NOW(), NOW()),
    (18, '剧情', NULL, 'ENABLED', 2, NOW(), NOW()),
    (28, '动作', NULL, 'ENABLED', 3, NOW(), NOW()),
    (35, '喜剧', NULL, 'ENABLED', 4, NOW(), NOW()),
    (53, '惊悚', NULL, 'ENABLED', 5, NOW(), NOW()),
    (80, '犯罪', NULL, 'ENABLED', 6, NOW(), NOW()),
    (878, '科幻', NULL, 'ENABLED', 7, NOW(), NOW()),
    (10749, '爱情', NULL, 'ENABLED', 8, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    status = VALUES(status),
    sort_no = VALUES(sort_no),
    updated_at = NOW();

INSERT INTO tag (
    id,
    name,
    tag_type,
    status,
    created_at,
    updated_at
) VALUES
    (900000000000001001, '经典', 'THEME', 'ENABLED', NOW(), NOW()),
    (900000000000001002, '奥斯卡', 'THEME', 'ENABLED', NOW(), NOW()),
    (900000000000001003, '赛博朋克', 'THEME', 'ENABLED', NOW(), NOW()),
    (900000000000001004, '治愈', 'THEME', 'ENABLED', NOW(), NOW()),
    (900000000000001005, '反转', 'THEME', 'ENABLED', NOW(), NOW()),
    (900000000000001006, '东亚电影', 'THEME', 'ENABLED', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    tag_type = VALUES(tag_type),
    status = VALUES(status),
    updated_at = NOW();

INSERT INTO movie (
    id,
    source_movie_code,
    title,
    original_title,
    summary,
    poster_url,
    release_date,
    release_year,
    runtime_minutes,
    language,
    region,
    status,
    source_id,
    created_at,
    updated_at
) VALUES
    (238, '238', '教父', 'The Godfather', '黑手党家族权力交替中的亲情、忠诚与背叛。', 'https://image.tmdb.org/t/p/w500/3bhkrj58Vtu7enYsRolD1fZdja1.jpg', '1972-03-14', 1972, 175, 'en', 'US', 'ONLINE', 1, NOW(), NOW()),
    (603, '603', '黑客帝国', 'The Matrix', '程序员尼奥发现现实世界背后的矩阵真相。', 'https://image.tmdb.org/t/p/w500/f89U3ADr1oiB1s9GkdPOEpXUk5H.jpg', '1999-03-31', 1999, 136, 'en', 'US', 'ONLINE', 1, NOW(), NOW()),
    (129, '129', '千与千寻', '千と千尋の神隠し', '少女千寻误入神灵世界，并在成长中找回勇气。', 'https://image.tmdb.org/t/p/w500/39wmItIWsg5sZMyRUHLkWBcuVCM.jpg', '2001-07-20', 2001, 125, 'ja', 'JP', 'ONLINE', 1, NOW(), NOW()),
    (372058, '372058', '你的名字。', '君の名は。', '两名少年少女在梦境中交换身体并试图改变命运。', 'https://image.tmdb.org/t/p/w500/q719jXXEzOoYaps6babgKnONONX.jpg', '2016-08-26', 2016, 106, 'ja', 'JP', 'ONLINE', 1, NOW(), NOW()),
    (496243, '496243', '寄生虫', '기생충', '两个阶层家庭的交错关系逐渐滑向失控。', 'https://image.tmdb.org/t/p/w500/7IiTTgloJzvGI1TAYymCfbfl3vT.jpg', '2019-05-30', 2019, 132, 'ko', 'KR', 'ONLINE', 1, NOW(), NOW()),
    (550, '550', '搏击俱乐部', 'Fight Club', '失眠白领与神秘肥皂商共同建立地下搏击组织。', 'https://image.tmdb.org/t/p/w500/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg', '1999-10-15', 1999, 139, 'en', 'US', 'ONLINE', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    original_title = VALUES(original_title),
    summary = VALUES(summary),
    poster_url = VALUES(poster_url),
    release_date = VALUES(release_date),
    release_year = VALUES(release_year),
    runtime_minutes = VALUES(runtime_minutes),
    language = VALUES(language),
    region = VALUES(region),
    status = VALUES(status),
    source_id = VALUES(source_id),
    updated_at = NOW();

INSERT INTO movie_genre (id, movie_id, genre_id) VALUES
    (23800018, 238, 18),
    (23800080, 238, 80),
    (60300878, 603, 878),
    (60300028, 603, 28),
    (12900016, 129, 16),
    (12900018, 129, 18),
    (372058016, 372058, 16),
    (372058018, 372058, 18),
    (372058749, 372058, 10749),
    (496243018, 496243, 18),
    (496243053, 496243, 53),
    (55000018, 550, 18),
    (55000053, 550, 53)
ON DUPLICATE KEY UPDATE
    genre_id = VALUES(genre_id);

INSERT INTO movie_tag (id, movie_id, tag_id, weight) VALUES
    (900000000000010001, 238, 900000000000001001, 1.0000),
    (900000000000010002, 238, 900000000000001002, 0.9000),
    (900000000000010003, 603, 900000000000001003, 1.0000),
    (900000000000010004, 129, 900000000000001004, 1.0000),
    (900000000000010005, 372058, 900000000000001004, 0.9000),
    (900000000000010006, 496243, 900000000000001002, 1.0000),
    (900000000000010007, 496243, 900000000000001006, 0.9000),
    (900000000000010008, 550, 900000000000001005, 1.0000)
ON DUPLICATE KEY UPDATE
    weight = VALUES(weight);

INSERT INTO movie_rating (
    id,
    movie_id,
    user_id,
    score,
    status,
    created_at,
    updated_at
) VALUES
    (900000000000020001, 238, 1, 9.5, 'ACTIVE', NOW() - INTERVAL 6 DAY, NOW()),
    (900000000000020002, 238, 900000000000000001, 9.0, 'ACTIVE', NOW() - INTERVAL 5 DAY, NOW()),
    (900000000000020003, 603, 1, 9.0, 'ACTIVE', NOW() - INTERVAL 5 DAY, NOW()),
    (900000000000020004, 603, 900000000000000002, 8.5, 'ACTIVE', NOW() - INTERVAL 4 DAY, NOW()),
    (900000000000020005, 129, 1, 9.5, 'ACTIVE', NOW() - INTERVAL 4 DAY, NOW()),
    (900000000000020006, 129, 900000000000000001, 9.0, 'ACTIVE', NOW() - INTERVAL 3 DAY, NOW()),
    (900000000000020007, 372058, 1, 8.5, 'ACTIVE', NOW() - INTERVAL 3 DAY, NOW()),
    (900000000000020008, 496243, 900000000000000002, 9.0, 'ACTIVE', NOW() - INTERVAL 2 DAY, NOW()),
    (900000000000020009, 550, 1, 8.0, 'ACTIVE', NOW() - INTERVAL 1 DAY, NOW())
ON DUPLICATE KEY UPDATE
    score = VALUES(score),
    status = VALUES(status),
    updated_at = NOW();

INSERT INTO movie_review (
    id,
    movie_id,
    user_id,
    score,
    content,
    sentiment_label,
    sentiment_score,
    sentiment_model_name,
    sentiment_model_version,
    language_code,
    analyzed_at,
    audit_status,
    like_count,
    reply_count,
    created_at,
    updated_at
) VALUES
    (900000000000030001, 238, 1, 9.5, '节奏沉稳但每一场戏都有重量，家族权力交替拍得非常有压迫感。', 'POSITIVE', 0.9123, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 6 DAY, NOW()),
    (900000000000030002, 238, 900000000000000001, 9.0, '人物关系复杂却不混乱，最后的平行剪辑非常经典。', 'POSITIVE', 0.8875, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 5 DAY, NOW()),
    (900000000000030003, 603, 1, 9.0, '世界观很酷，动作设计和哲学设定结合得很自然。', 'POSITIVE', 0.9011, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 5 DAY, NOW()),
    (900000000000030004, 603, 900000000000000002, 8.0, '中段解释设定略多，但视觉风格至今仍然很有辨识度。', 'NEUTRAL', 0.5312, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 4 DAY, NOW()),
    (900000000000030005, 129, 900000000000000001, 9.5, '画面温柔又有想象力，千寻成长的过程特别打动人。', 'POSITIVE', 0.9432, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 4 DAY, NOW()),
    (900000000000030006, 372058, 1, 8.5, '情绪推进很强，音乐和画面配合得很好，只是结尾略显刻意。', 'NEUTRAL', 0.6021, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 3 DAY, NOW()),
    (900000000000030007, 496243, 900000000000000002, 9.0, '黑色幽默和社会隐喻都很锋利，后半段的失控令人窒息。', 'POSITIVE', 0.8617, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 2 DAY, NOW()),
    (900000000000030008, 550, 1, 7.0, '想法很大胆，但部分表达比较尖锐，不一定适合所有观众。', 'NEUTRAL', 0.4864, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 1 DAY, NOW()),
    (900000000000030009, 550, 900000000000000001, 5.5, '前半段有吸引力，但后面情绪过于躁动，我有些难以投入。', 'NEGATIVE', 0.2142, 'seed', 'manual', 'zh-CN', NOW(), 'APPROVED', 0, 0, NOW() - INTERVAL 18 HOUR, NOW()),
    (900000000000030010, 129, 900000000000000002, 9.0, '再次看还是会被无脸男和海上列车打动，细节太丰富了。', NULL, NULL, NULL, NULL, 'zh-CN', NULL, 'APPROVED', 0, 0, NOW() - INTERVAL 12 HOUR, NOW()),
    (900000000000030011, 496243, 1, 8.0, '地下室揭开以后节奏突然变得很紧张，适合用来验证情感分析。', NULL, NULL, NULL, NULL, 'zh-CN', NULL, 'APPROVED', 0, 0, NOW() - INTERVAL 10 HOUR, NOW()),
    (900000000000030012, 603, 900000000000000001, 8.5, '如果系统能识别这条中文评论的正向情绪，就说明 ETL 链路基本可用了。', NULL, NULL, NULL, NULL, 'zh-CN', NULL, 'APPROVED', 0, 0, NOW() - INTERVAL 8 HOUR, NOW())
ON DUPLICATE KEY UPDATE
    movie_id = VALUES(movie_id),
    user_id = VALUES(user_id),
    score = VALUES(score),
    content = VALUES(content),
    sentiment_label = VALUES(sentiment_label),
    sentiment_score = VALUES(sentiment_score),
    sentiment_model_name = VALUES(sentiment_model_name),
    sentiment_model_version = VALUES(sentiment_model_version),
    language_code = VALUES(language_code),
    analyzed_at = VALUES(analyzed_at),
    audit_status = VALUES(audit_status),
    updated_at = NOW();

INSERT IGNORE INTO review_like (
    id,
    review_id,
    user_id,
    created_at
) VALUES
    (900000000000040001, 900000000000030001, 900000000000000001, NOW() - INTERVAL 5 DAY),
    (900000000000040002, 900000000000030001, 900000000000000002, NOW() - INTERVAL 4 DAY),
    (900000000000040003, 900000000000030003, 900000000000000001, NOW() - INTERVAL 4 DAY),
    (900000000000040004, 900000000000030005, 1, NOW() - INTERVAL 3 DAY),
    (900000000000040005, 900000000000030007, 1, NOW() - INTERVAL 1 DAY),
    (900000000000040006, 900000000000030010, 1, NOW() - INTERVAL 6 HOUR),
    (900000000000040007, 900000000000030012, 900000000000000002, NOW() - INTERVAL 5 HOUR);

UPDATE movie_review r
LEFT JOIN (
    SELECT review_id, COUNT(1) AS like_count
    FROM review_like
    WHERE review_id BETWEEN 900000000000030001 AND 900000000000030012
    GROUP BY review_id
) l ON l.review_id = r.id
SET r.like_count = COALESCE(l.like_count, 0),
    r.updated_at = NOW()
WHERE r.id BETWEEN 900000000000030001 AND 900000000000030012;

INSERT INTO movie_rating_summary (
    movie_id,
    avg_score,
    score_count,
    positive_review_count,
    negative_review_count,
    updated_at
)
SELECT
    m.id,
    COALESCE(ROUND(AVG(CASE WHEN mr.status = 'ACTIVE' THEN mr.score END), 2), 0.00) AS avg_score,
    COALESCE(SUM(CASE WHEN mr.status = 'ACTIVE' THEN 1 ELSE 0 END), 0) AS score_count,
    COALESCE((
        SELECT COUNT(1)
        FROM movie_review rv
        WHERE rv.movie_id = m.id
          AND rv.audit_status = 'APPROVED'
          AND rv.sentiment_label = 'POSITIVE'
    ), 0) AS positive_review_count,
    COALESCE((
        SELECT COUNT(1)
        FROM movie_review rv
        WHERE rv.movie_id = m.id
          AND rv.audit_status = 'APPROVED'
          AND rv.sentiment_label = 'NEGATIVE'
    ), 0) AS negative_review_count,
    NOW()
FROM movie m
LEFT JOIN movie_rating mr ON mr.movie_id = m.id
WHERE m.id IN (238, 603, 129, 372058, 496243, 550)
GROUP BY m.id
ON DUPLICATE KEY UPDATE
    avg_score = VALUES(avg_score),
    score_count = VALUES(score_count),
    positive_review_count = VALUES(positive_review_count),
    negative_review_count = VALUES(negative_review_count),
    updated_at = NOW();

INSERT INTO user_behavior_log (
    id,
    user_id,
    behavior_type,
    target_type,
    target_id,
    trace_id,
    extra_json,
    created_at
) VALUES
    (900000000000050001, 1, 'VIEW_MOVIE', 'MOVIE', 238, 'seed-trace', JSON_OBJECT('source', 'dev-seed'), NOW() - INTERVAL 3 HOUR),
    (900000000000050002, 1, 'RATE_MOVIE', 'MOVIE', 238, 'seed-trace', JSON_OBJECT('score', 9.5), NOW() - INTERVAL 2 HOUR),
    (900000000000050003, 900000000000000001, 'CREATE_REVIEW', 'MOVIE', 129, 'seed-trace', JSON_OBJECT('reviewId', 900000000000030010), NOW() - INTERVAL 1 HOUR),
    (900000000000050004, 900000000000000002, 'LIKE_REVIEW', 'REVIEW', 900000000000030012, 'seed-trace', JSON_OBJECT('source', 'dev-seed'), NOW() - INTERVAL 30 MINUTE)
ON DUPLICATE KEY UPDATE
    user_id = VALUES(user_id),
    behavior_type = VALUES(behavior_type),
    target_type = VALUES(target_type),
    target_id = VALUES(target_id),
    trace_id = VALUES(trace_id),
    extra_json = VALUES(extra_json),
    created_at = VALUES(created_at);
