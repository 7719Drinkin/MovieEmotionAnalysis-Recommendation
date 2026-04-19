from dataclasses import dataclass
import os

from dotenv import load_dotenv

load_dotenv()


def _get_int(name: str, default: int) -> int:
    value = os.getenv(name)
    if value is None or value.strip() == "":
        return default
    return int(value)


@dataclass(frozen=True)
class Settings:
    backend_base_url: str = os.getenv("BACKEND_BASE_URL", "http://127.0.0.1:8080")
    callback_secret: str = os.getenv("PYTHON_ETL_CALLBACK_SECRET", "")

    mysql_host: str = os.getenv("MYSQL_HOST", "127.0.0.1")
    mysql_port: int = _get_int("MYSQL_PORT", 3306)
    mysql_database: str = os.getenv("MYSQL_DATABASE", "movie_data_analysis")
    mysql_username: str = os.getenv("MYSQL_USERNAME", "movie_app")
    mysql_password: str = os.getenv("MYSQL_PASSWORD", "movie_app_dev")

    tmdb_base_url: str = os.getenv("TMDB_BASE_URL", "https://api.themoviedb.org/3")
    tmdb_image_base_url: str = os.getenv("TMDB_IMAGE_BASE_URL", "https://image.tmdb.org/t/p")
    tmdb_api_key: str = os.getenv("TMDB_API_KEY", "")
    tmdb_bearer_token: str = os.getenv("TMDB_BEARER_TOKEN", "")
    tmdb_default_language: str = os.getenv("TMDB_DEFAULT_LANGUAGE", "zh-CN")
    tmdb_default_region: str = os.getenv("TMDB_DEFAULT_REGION", "CN")
    tmdb_max_pages: int = _get_int("TMDB_MAX_PAGES", 2)


def get_settings() -> Settings:
    return Settings()
