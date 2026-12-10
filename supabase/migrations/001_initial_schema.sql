-- ============================================================================
-- Konexão Prompt Builder — Schema Completo Supabase (PostgreSQL)
-- Script idempotente para colar diretamente no SQL Editor do Supabase
-- ============================================================================

-- Extensão para geração de UUIDs
create extension if not exists "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. Tabela profiles (espelho de auth.users com papel e dados do utilizador)
-- ----------------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  role text not null default 'USER' check (role in ('USER', 'ADMIN')),
  full_name text,
  residence text,
  display_phone text,
  master_code_hash text,
  created_at timestamptz not null default now()
);

-- Garante que colunas novas existem caso a tabela já tenha sido criada antes
alter table public.profiles add column if not exists full_name text;
alter table public.profiles add column if not exists residence text;
alter table public.profiles add column if not exists display_phone text;
alter table public.profiles add column if not exists master_code_hash text;

-- Função trigger: cria automaticamente o perfil aquando do registo em auth.users
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, email, role)
  values (new.id, coalesce(new.email, ''), 'USER')
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- ----------------------------------------------------------------------------
-- 2. Tabela prompts (histórico de prompts gerados por utilizador)
-- ----------------------------------------------------------------------------
create table if not exists public.prompts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  title text not null default 'Prompt sem título',
  app_type text not null,
  answers_json jsonb not null default '{}'::jsonb,
  generated_prompt text,
  template_version int not null default 1,
  created_at timestamptz not null default now()
);

create index if not exists idx_prompts_user_created
  on public.prompts (user_id, created_at desc);

-- ----------------------------------------------------------------------------
-- 3. Tabela admin_settings (SINGLETON de configuração global)
-- ----------------------------------------------------------------------------
create table if not exists public.admin_settings (
  id boolean primary key default true check (id),
  version_template text not null default '',
  template_version int not null default 1,
  updated_at timestamptz not null default now()
);

-- Seed inicial com 1 linha singleton
insert into public.admin_settings (id, version_template, template_version)
values (
  true,
  'Template base do Konexão Prompt Builder — edita-me no Admin.',
  1
)
on conflict (id) do nothing;

-- ----------------------------------------------------------------------------
-- 4. Tabela generation_log (controlo de rate limit de gerações)
-- ----------------------------------------------------------------------------
create table if not exists public.generation_log (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now()
);

create index if not exists idx_gen_log_user_time
  on public.generation_log (user_id, created_at desc);

-- ----------------------------------------------------------------------------
-- 5. Funções auxiliares de autorização e rate limit
-- ----------------------------------------------------------------------------

-- Verifica se o utilizador autenticado tem papel ADMIN
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'ADMIN'
  );
$$;

-- Verifica se o utilizador autenticado está abaixo do limite de 5 gerações/hora
create or replace function public.check_rate_limit()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select count(*) < 5
  from public.generation_log
  where user_id = auth.uid()
    and created_at > now() - interval '1 hour';
$$;

-- ----------------------------------------------------------------------------
-- 6. Row Level Security (RLS)
-- ----------------------------------------------------------------------------
alter table public.profiles enable row level security;
alter table public.prompts enable row level security;
alter table public.admin_settings enable row level security;
alter table public.generation_log enable row level security;

-- Políticas: profiles
drop policy if exists "profiles_self_select" on public.profiles;
create policy "profiles_self_select"
  on public.profiles
  for select
  using (id = auth.uid() or public.is_admin());

drop policy if exists "profiles_self_insert" on public.profiles;
create policy "profiles_self_insert"
  on public.profiles
  for insert
  with check (id = auth.uid() and role = 'USER');

drop policy if exists "profiles_self_update" on public.profiles;
create policy "profiles_self_update"
  on public.profiles
  for update
  using (id = auth.uid())
  with check (id = auth.uid() and role = 'USER');

-- Políticas: prompts
drop policy if exists "prompts_owner_select" on public.prompts;
create policy "prompts_owner_select"
  on public.prompts
  for select
  using (user_id = auth.uid() or public.is_admin());

drop policy if exists "prompts_owner_insert" on public.prompts;
create policy "prompts_owner_insert"
  on public.prompts
  for insert
  with check (user_id = auth.uid());

drop policy if exists "prompts_owner_delete" on public.prompts;
create policy "prompts_owner_delete"
  on public.prompts
  for delete
  using (user_id = auth.uid());

-- Políticas: admin_settings
drop policy if exists "settings_read_all" on public.admin_settings;
create policy "settings_read_all"
  on public.admin_settings
  for select
  using (auth.role() = 'authenticated');

drop policy if exists "settings_admin_write" on public.admin_settings;
create policy "settings_admin_write"
  on public.admin_settings
  for update
  using (public.is_admin())
  with check (public.is_admin());

-- Políticas: generation_log
drop policy if exists "gen_log_owner" on public.generation_log;
create policy "gen_log_owner"
  on public.generation_log
  for all
  using (user_id = auth.uid())
  with check (user_id = auth.uid());
