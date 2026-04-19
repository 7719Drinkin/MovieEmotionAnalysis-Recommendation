from typing import Any

from pymysql.connections import Connection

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

    def _build_image_url(self, poster_path: str | None) -> str | None:
        if not poster_path:
            return None
        return self._settings.tmdb_image_base_url.rstrip("/") + "/w500" + poster_path

    def _extract_region(self, movie: dict[str, Any]) -> str | None:
        countries = movie.get("production_countries") or []
        if not countries:
            return None
        return countries[0].get("iso_3166_1")

    def _normalize_release_date(self, release_date: str | None) -> str | None:
        if not release_date:
            return None
        return release_date
