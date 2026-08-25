-- Refresh JWT with jti can exceed 255; keep headroom for HS512 tokens
ALTER TABLE refresh_tokens ALTER COLUMN token TYPE VARCHAR(1000);
