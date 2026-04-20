from typing import Any
import hashlib

from pymysql.connections import Connection
from pymysql.cursors import DictCursor

from app.config import Settings


class MovieRepository:
    def __init__(self, settings: Settings) -> None:
        self._settings = settings

    def upsert_genres(self, connection: Connection, genres: list[dict[str, Any]]) -> int:
        if not genres:
            return 0

        sql = """
            INSERT INTO genre (
                id,
                name,
                parent_id,
                status,
                sort_no,
                created_at,
                updated_at
            ) VALUES (
                %s,
                %s,
                NULL,
                'ENABLED',
                %s,
                NOW(),
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                status = 'ENABLED',
                sort_no = VALUES(sort_no),
                updated_at = NOW()
        """
        rows = [(int(item["id"]), item["name"], index + 1) for index, item in enumerate(genres)]
        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)
        return len(rows)

    def upsert_movie(self, connection: Connection, source_id: int, movie: dict[str, Any]) -> int:
        movie_id = int(movie["id"])
        release_date = self._normalize_release_date(movie.get("release_date"))
        release_year = int(release_date[:4]) if release_date else None
        poster_url = self._build_image_url(movie.get("poster_path"))
        region = self._extract_region(movie)

        sql = """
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
            ) VALUES (
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                'ONLINE',
                %s,
                NOW(),
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                source_movie_code = VALUES(source_movie_code),
                title = VALUES(title),
                original_title = VALUES(original_title),
                summary = VALUES(summary),
                poster_url = VALUES(poster_url),
                release_date = VALUES(release_date),
                release_year = VALUES(release_year),
                runtime_minutes = VALUES(runtime_minutes),
                language = VALUES(language),
                region = VALUES(region),
                status = IF(status = 'OFFLINE', status, VALUES(status)),
                source_id = VALUES(source_id),
                updated_at = NOW()
        """
        values = (
            movie_id,
            str(movie_id),
            movie.get("title") or movie.get("original_title") or str(movie_id),
            movie.get("original_title"),
            movie.get("overview"),
            poster_url,
            release_date,
            release_year,
            movie.get("runtime"),
            movie.get("original_language"),
            region,
            source_id,
        )
        with connection.cursor() as cursor:
            cursor.execute(sql, values)
        return movie_id

    def upsert_movie_genres(self, connection: Connection, movie_id: int, genres: list[dict[str, Any]]) -> int:
        if not genres:
            return 0

        sql = """
            INSERT INTO movie_genre (
                id,
                movie_id,
                genre_id
            ) VALUES (
                %s,
                %s,
                %s
            )
            ON DUPLICATE KEY UPDATE
                genre_id = VALUES(genre_id)
        """
        rows = []
        for item in genres:
            genre_id = int(item["id"])
            rows.append((movie_id * 100000 + genre_id, movie_id, genre_id))

        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)
        return len(rows)

    def upsert_credits(self, connection: Connection, movie_id: int, credits: dict[str, Any]) -> int:
        people_rows: dict[int, tuple[Any, ...]] = {}
        relation_rows: list[tuple[Any, ...]] = []

        for item in credits.get("crew") or []:
            relation_type = self._crew_relation_type(item)
            if relation_type is None:
                continue
            person_id = int(item["id"])
            people_rows[person_id] = self._person_row(item)
            relation_rows.append(self._movie_person_row(movie_id, person_id, relation_type, item.get("order") or 0))

        for item in credits.get("cast") or []:
            order = int(item.get("order") or 0)
            relation_type = "STARRING" if order <= 2 else "ACTOR"
            person_id = int(item["id"])
            people_rows[person_id] = self._person_row(item)
            relation_rows.append(self._movie_person_row(movie_id, person_id, relation_type, order))

        if people_rows:
            self._upsert_people(connection, list(people_rows.values()))
        if relation_rows:
            self._upsert_movie_people(connection, relation_rows)
        return len(relation_rows)

    def upsert_movie_media(self, connection: Connection, movie_id: int, images: dict[str, Any]) -> int:
        rows: list[tuple[Any, ...]] = []
        for index, item in enumerate((images.get("backdrops") or [])[:12]):
            image_url = self._build_backdrop_url(item.get("file_path"))
            if image_url:
                rows.append((self._stable_id(f"{movie_id}:BACKDROP:{image_url}"), movie_id, "BACKDROP", image_url, index + 1))

        if not rows:
            return 0

        sql = """
            INSERT INTO movie_media (
                id,
                movie_id,
                media_type,
                media_url,
                sort_no,
                status,
                created_at,
                updated_at
            ) VALUES (
                %s,
                %s,
                %s,
                %s,
                %s,
                'ENABLED',
                NOW(),
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                media_type = VALUES(media_type),
                sort_no = VALUES(sort_no),
                status = 'ENABLED',
                updated_at = NOW()
        """
        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)
        return len(rows)

    def upsert_keywords(self, connection: Connection, movie_id: int, keywords: dict[str, Any]) -> int:
        keyword_items = keywords.get("keywords") or keywords.get("results") or []
        if not keyword_items:
            return 0

        tag_rows = []
        movie_tag_rows = []
        for item in keyword_items:
            tag_id = int(item["id"])
            tag_rows.append((tag_id, item["name"]))
            movie_tag_rows.append((self._stable_id(f"{movie_id}:TAG:{tag_id}"), movie_id, tag_id))

        tag_sql = """
            INSERT INTO tag (
                id,
                name,
                tag_type,
                status,
                created_at,
                updated_at
            ) VALUES (
                %s,
                %s,
                'THEME',
                'ENABLED',
                NOW(),
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                status = 'ENABLED',
                updated_at = NOW()
        """
        movie_tag_sql = """
            INSERT INTO movie_tag (
                id,
                movie_id,
                tag_id,
                weight
            ) VALUES (
                %s,
                %s,
                %s,
                1.0000
            )
            ON DUPLICATE KEY UPDATE
                weight = VALUES(weight)
        """
        with connection.cursor() as cursor:
            cursor.executemany(tag_sql, tag_rows)
            cursor.executemany(movie_tag_sql, movie_tag_rows)
        return len(tag_rows)

    def select_reviews_for_sentiment(
            self,
            connection: Connection,
            batch_size: int,
            force_reanalyze: bool,
            movie_id: int | None = None) -> list[dict[str, Any]]:
        sql = """
            SELECT
                id,
                movie_id,
                content
            FROM movie_review
            WHERE audit_status = 'APPROVED'
              AND content IS NOT NULL
              AND TRIM(content) != ''
        """
        params: list[Any] = []
        if not force_reanalyze:
            sql += " AND (sentiment_label IS NULL OR sentiment_score IS NULL)"
        if movie_id is not None:
            sql += " AND movie_id = %s"
            params.append(movie_id)
        sql += " ORDER BY created_at ASC, id ASC LIMIT %s"
        params.append(batch_size)

        with connection.cursor(DictCursor) as cursor:
            cursor.execute(sql, params)
            rows = cursor.fetchall()
        return list(rows)

    def update_review_sentiments(self, connection: Connection, rows: list[tuple[Any, ...]]) -> int:
        if not rows:
            return 0

        sql = """
            UPDATE movie_review
            SET sentiment_label = %s,
                sentiment_score = %s,
                sentiment_model_name = %s,
                sentiment_model_version = %s,
                language_code = COALESCE(language_code, %s),
                analyzed_at = NOW(),
                updated_at = NOW()
            WHERE id = %s
        """
        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)
        return len(rows)

    def refresh_rating_summary_sentiment_counts(self, connection: Connection, movie_ids: list[int]) -> None:
        unique_movie_ids = sorted(set(movie_ids))
        if not unique_movie_ids:
            return

        placeholders = ", ".join(["%s"] * len(unique_movie_ids))
        insert_sql = f"""
            INSERT INTO movie_rating_summary (
                movie_id,
                avg_score,
                score_count,
                positive_review_count,
                negative_review_count,
                updated_at
            )
            SELECT
                id,
                0.00,
                0,
                0,
                0,
                NOW()
            FROM movie
            WHERE id IN ({placeholders})
            ON DUPLICATE KEY UPDATE updated_at = updated_at
        """
        update_sql = f"""
            UPDATE movie_rating_summary s
            INNER JOIN (
                SELECT
                    movie_id,
                    SUM(CASE WHEN sentiment_label = 'POSITIVE' THEN 1 ELSE 0 END) AS positive_count,
                    SUM(CASE WHEN sentiment_label = 'NEGATIVE' THEN 1 ELSE 0 END) AS negative_count
                FROM movie_review
                WHERE audit_status = 'APPROVED'
                  AND movie_id IN ({placeholders})
                GROUP BY movie_id
            ) r ON r.movie_id = s.movie_id
            SET s.positive_review_count = r.positive_count,
                s.negative_review_count = r.negative_count,
                s.updated_at = NOW()
        """
        with connection.cursor() as cursor:
            cursor.execute(insert_sql, unique_movie_ids)
            cursor.execute(update_sql, unique_movie_ids)

    def _build_image_url(self, poster_path: str | None) -> str | None:
        if not poster_path:
            return None
        return self._settings.tmdb_image_base_url.rstrip("/") + "/w500" + poster_path

    def _build_backdrop_url(self, file_path: str | None) -> str | None:
        if not file_path:
            return None
        return self._settings.tmdb_image_base_url.rstrip("/") + "/w780" + file_path

    def _extract_region(self, movie: dict[str, Any]) -> str | None:
        countries = movie.get("production_countries") or []
        if not countries:
            return None
        return countries[0].get("iso_3166_1")

    def _normalize_release_date(self, release_date: str | None) -> str | None:
        if not release_date:
            return None
        return release_date

    def _upsert_people(self, connection: Connection, rows: list[tuple[Any, ...]]) -> None:
        sql = """
            INSERT INTO person (
                id,
                name,
                foreign_name,
                gender,
                birthday,
                avatar_url,
                profile,
                status,
                created_at,
                updated_at
            ) VALUES (
                %s,
                %s,
                %s,
                %s,
                NULL,
                %s,
                NULL,
                'ENABLED',
                NOW(),
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                foreign_name = VALUES(foreign_name),
                gender = VALUES(gender),
                avatar_url = VALUES(avatar_url),
                status = 'ENABLED',
                updated_at = NOW()
        """
        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)

    def _upsert_movie_people(self, connection: Connection, rows: list[tuple[Any, ...]]) -> None:
        sql = """
            INSERT INTO movie_person (
                id,
                movie_id,
                person_id,
                relation_type,
                sort_no,
                created_at
            ) VALUES (
                %s,
                %s,
                %s,
                %s,
                %s,
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                sort_no = VALUES(sort_no)
        """
        with connection.cursor() as cursor:
            cursor.executemany(sql, rows)

    def _person_row(self, item: dict[str, Any]) -> tuple[Any, ...]:
        return (
            int(item["id"]),
            item.get("name") or item.get("original_name") or str(item["id"]),
            item.get("original_name"),
            self._gender_name(item.get("gender")),
            self._build_profile_url(item.get("profile_path")),
        )

    def _movie_person_row(self, movie_id: int, person_id: int, relation_type: str, sort_no: int) -> tuple[Any, ...]:
        return (
            self._stable_id(f"{movie_id}:{person_id}:{relation_type}"),
            movie_id,
            person_id,
            relation_type,
            sort_no,
        )

    def _crew_relation_type(self, item: dict[str, Any]) -> str | None:
        job = item.get("job") or ""
        department = item.get("department") or ""
        if job == "Director":
            return "DIRECTOR"
        if department == "Writing" or "Writer" in job or "Screenplay" in job:
            return "WRITER"
        return None

    def _gender_name(self, gender: Any) -> str:
        if gender == 1:
            return "FEMALE"
        if gender == 2:
            return "MALE"
        return "UNKNOWN"

    def _build_profile_url(self, profile_path: str | None) -> str | None:
        if not profile_path:
            return None
        return self._settings.tmdb_image_base_url.rstrip("/") + "/w185" + profile_path

    def _stable_id(self, value: str) -> int:
        return int(hashlib.sha1(value.encode("utf-8")).hexdigest()[:15], 16)
