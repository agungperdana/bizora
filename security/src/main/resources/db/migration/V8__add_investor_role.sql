-- The role given to accounts registered for investors. It starts without permissions.
INSERT INTO bizora_security_role (id, name, version)
SELECT CAST('00000000-0000-0000-0000-000000000002' AS UUID), 'INVESTOR', 0
WHERE NOT EXISTS (SELECT 1 FROM bizora_security_role WHERE name = 'INVESTOR');
