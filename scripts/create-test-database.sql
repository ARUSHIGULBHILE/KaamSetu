-- Run once against local MySQL before running repository/integration tests:
--   mysql -u root -p < scripts/create-test-database.sql
CREATE DATABASE IF NOT EXISTS kaamsetu_test
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
