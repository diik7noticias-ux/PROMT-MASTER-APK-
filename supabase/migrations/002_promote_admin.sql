-- Executar UMA vez após o registo do utilizador admin.
-- Substituir pelo email real antes de executar.
update public.profiles
set role = 'ADMIN'
where email = 'teu-email@exemplo.com';
