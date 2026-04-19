# MovieDataAnalysis ETL Service

FastAPI execution service for source synchronization jobs. Spring Boot owns task records and callbacks; this service executes TMDb synchronization and writes first-stage movie data into MySQL.

## Local Start

```powershell
cd E:\python爬虫项目\MovieDataAnalysis\MovieDataAnalysis-etl
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
Copy-Item .env.example .env
```

Fill `TMDB_API_KEY` or `TMDB_BEARER_TOKEN` in `.env`, then start:

```powershell
uvicorn app.main:app --host 0.0.0.0 --port 9000 --reload
```

Health check:

```powershell
Invoke-RestMethod http://127.0.0.1:9000/health
```

## Current Scope

- `POST /jobs/run`: accepts `SOURCE_SYNC` tasks from Spring Boot.
- `POST /jobs/stop`: records a cooperative stop flag for the given `jobId + runId`.
- TMDb sync currently covers genre dictionary, popular movie list, movie detail, and movie-genre relation.
- MySQL writes target `genre`, `movie`, and `movie_genre`.
- Callback signature is enabled only when `PYTHON_ETL_CALLBACK_SECRET` is non-empty.
