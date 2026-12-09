-- Run once against local MySQL before starting the backend:
--   mysql -u root -p < scripts/create-database.sql
CREATE DATABASE IF NOT EXISTS kaamsetu
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
