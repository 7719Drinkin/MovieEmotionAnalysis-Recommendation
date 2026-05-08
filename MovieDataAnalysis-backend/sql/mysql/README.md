# MySQL Scripts

- `001_init_schema.sql`: first-stage business schema for MySQL 8.0+.
- `002_dev_seed.sql`: local development seed data, inserts the default TMDb data source configuration plus stable movie, user, rating, review, like, tag and behavior samples.
- `003_add_movie_media.sql`: adds movie media resources produced by TMDb image synchronization.
- `004_add_file_resource.sql`: adds uploaded image metadata used by `/api/v1/files/images`.
- `005_add_topic_media_and_comment_like.sql`: adds topic images, topic comment images and topic comment likes.

Notes:
- The phase-1 schema intentionally does not create database-level foreign keys.
- Run the scripts after creating the `movie_data_analysis` database.
- Prefer `scripts/dev/Apply-DevSeed.ps1` for local reseeding because it also clears stale Redis development caches.
