-- USER_MANAGE and ROLE_MANAGE are replaced by view, create, update and remove.
INSERT INTO bizora_security_role_permission (role_id, permission)
SELECT p.role_id, CONCAT(REPLACE(p.permission, 'MANAGE', ''), a.action)
FROM bizora_security_role_permission p
CROSS JOIN (VALUES ('VIEW'), ('CREATE'), ('UPDATE'), ('REMOVE')) AS a(action)
WHERE p.permission IN ('USER_MANAGE', 'ROLE_MANAGE');

DELETE FROM bizora_security_role_permission
WHERE permission IN ('USER_MANAGE', 'ROLE_MANAGE');
