-- Passwords are always bcrypt, so the algorithm prefix is not stored.
UPDATE bizora_security_user SET password_hash = SUBSTRING(password_hash FROM 9)
WHERE password_hash LIKE '{bcrypt}%';
