-- ============================================================================
-- Konexão Prompt Builder — Confirmação automática de contas Telefone+PIN & Admin
-- Executar no SQL Editor do Supabase
-- ============================================================================

-- 1. Trigger BEFORE INSERT em auth.users:
--    Auto-confirma contas criadas com Telefone + PIN (konexao.app.*@gmail.com)
--    mantendo a confirmação de e-mail exigida para outros registos (ex.: Admin).
create or replace function public.auto_confirm_phone_users()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
  if new.email like 'konexao.app.%@gmail.com' then
    new.email_confirmed_at := coalesce(new.email_confirmed_at, now());
  end if;
  return new;
end;
$$;

drop trigger if exists on_auth_user_auto_confirm on auth.users;
create trigger on_auth_user_auto_confirm
  before insert on auth.users
  for each row execute function public.auto_confirm_phone_users();

-- 2. Confirmar contas Telefone+PIN já existentes que tenham ficado pendentes
update auth.users
set email_confirmed_at = coalesce(email_confirmed_at, now())
where email like 'konexao.app.%@gmail.com'
  and email_confirmed_at is null;

-- 3. Confirmar o e-mail de Administração e garantir perfil ADMIN
update auth.users
set email_confirmed_at = coalesce(email_confirmed_at, now())
where lower(email) = lower('diik7noticias@gmail.com');

insert into public.profiles (id, email, role)
select id, email, 'ADMIN'
from auth.users
where lower(email) = lower('diik7noticias@gmail.com')
on conflict (id) do update
set role = 'ADMIN';
