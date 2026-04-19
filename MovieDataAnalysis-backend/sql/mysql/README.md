# MySQL Scripts

- `001_init_schema.sql`: first-stage business schema for MySQL 8.0+.
- `002_dev_seed.sql`: local development seed data, currently inserts the default TMDb data source configuration.
- `003_add_movie_media.sql`: adds movie media resources produced by TMDb image synchronization.

Notes:
- The phase-1 schema intentionally does not create database-level foreign keys.
- Run the scripts after creating the `movie_data_analysis` database.
