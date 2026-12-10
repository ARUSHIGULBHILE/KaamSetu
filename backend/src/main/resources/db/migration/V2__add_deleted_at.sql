-- Add soft-deletion timestamp for anonymised user accounts (DELETE /api/users/me).
ALTER TABLE users
    ADD COLUMN deleted_at DATETIME NULL;
