-- ==============================================================================
-- PRIVATECHAT - SUPABASE POSTGRESQL DATABASE SCHEMA & ROW LEVEL SECURITY (RLS)
-- ==============================================================================

-- Enable UUID extension
create extension if not exists "uuid-ossp";

-- 1. PROFILES TABLE
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    username text unique not null,
    display_name text not null,
    avatar_url text,
    bio text default '🔒 PrivateChat User',
    public_key text,
    is_online boolean default false,
    last_seen timestamptz default now(),
    created_at timestamptz default now()
);

alter table public.profiles enable row level security;

-- Profiles RLS: Anyone authenticated can view public profiles/usernames; users can only modify their own profile.
create policy "Public profiles are viewable by authenticated users"
    on public.profiles for select
    to authenticated
    using (true);

create policy "Users can update only their own profile"
    on public.profiles for update
    to authenticated
    using (auth.uid() = id);

create policy "Users can insert their own profile"
    on public.profiles for insert
    to authenticated
    with check (auth.uid() = id);

-- 2. CONVERSATIONS TABLE
create table if not exists public.conversations (
    id text primary key,
    created_at timestamptz default now(),
    updated_at timestamptz default now()
);

alter table public.conversations enable row level security;

-- 3. CONVERSATION MEMBERS TABLE
create table if not exists public.conversation_members (
    conversation_id text references public.conversations(id) on delete cascade,
    user_id uuid references public.profiles(id) on delete cascade,
    joined_at timestamptz default now(),
    primary key (conversation_id, user_id)
);

alter table public.conversation_members enable row level security;

-- Conversations RLS: Users can only select/access conversations they belong to
create policy "Users can view conversations they are member of"
    on public.conversations for select
    to authenticated
    using (
        exists (
            select 1 from public.conversation_members
            where conversation_members.conversation_id = conversations.id
            and conversation_members.user_id = auth.uid()
        )
    );

create policy "Users can view conversation members of their conversations"
    on public.conversation_members for select
    to authenticated
    using (
        user_id = auth.uid() or
        exists (
            select 1 from public.conversation_members cm
            where cm.conversation_id = conversation_members.conversation_id
            and cm.user_id = auth.uid()
        )
    );

create policy "Users can insert conversation members"
    on public.conversation_members for insert
    to authenticated
    with check (true);

-- 4. MESSAGES TABLE (End-to-End Encrypted)
create table if not exists public.messages (
    id text primary key,
    conversation_id text references public.conversations(id) on delete cascade,
    sender_id uuid references public.profiles(id) on delete cascade,
    recipient_id uuid references public.profiles(id) on delete cascade,
    ciphertext text not null,
    iv text not null,
    message_type text default 'TEXT',
    attachment_url text,
    attachment_duration int default 0,
    status text default 'SENT',
    created_at timestamptz default now()
);

alter table public.messages enable row level security;

create policy "Users can view messages sent to or by them"
    on public.messages for select
    to authenticated
    using (sender_id = auth.uid() or recipient_id = auth.uid());

create policy "Users can insert messages they author"
    on public.messages for insert
    to authenticated
    with check (sender_id = auth.uid());

create policy "Users can update message status (read receipts)"
    on public.messages for update
    to authenticated
    using (recipient_id = auth.uid());

-- 5. ATTACHMENTS TABLE
create table if not exists public.attachments (
    id uuid primary key default uuid_generate_v4(),
    message_id text references public.messages(id) on delete cascade,
    file_path text not null,
    mime_type text not null,
    file_size_bytes bigint,
    iv text not null,
    uploaded_by uuid references public.profiles(id) on delete cascade,
    created_at timestamptz default now()
);

alter table public.attachments enable row level security;

create policy "Attachments viewable by message participants"
    on public.attachments for select
    to authenticated
    using (
        exists (
            select 1 from public.messages
            where messages.id = attachments.message_id
            and (messages.sender_id = auth.uid() or messages.recipient_id = auth.uid())
        )
    );

create policy "Users can insert attachments"
    on public.attachments for insert
    to authenticated
    with check (uploaded_by = auth.uid());

-- 6. MESSAGE RECEIPTS TABLE
create table if not exists public.message_receipts (
    id uuid primary key default uuid_generate_v4(),
    message_id text references public.messages(id) on delete cascade,
    user_id uuid references public.profiles(id) on delete cascade,
    status text not null, -- DELIVERED, READ
    updated_at timestamptz default now()
);

alter table public.message_receipts enable row level security;

create policy "Receipts viewable by participants"
    on public.message_receipts for select
    to authenticated
    using (user_id = auth.uid());

create policy "Receipts insertable by recipient"
    on public.message_receipts for insert
    to authenticated
    with check (user_id = auth.uid());

-- 7. BLOCKS TABLE
create table if not exists public.blocks (
    blocker_id uuid references public.profiles(id) on delete cascade,
    blocked_id uuid references public.profiles(id) on delete cascade,
    created_at timestamptz default now(),
    primary key (blocker_id, blocked_id)
);

alter table public.blocks enable row level security;

create policy "Users can manage their own blocks"
    on public.blocks for all
    to authenticated
    using (blocker_id = auth.uid())
    with check (blocker_id = auth.uid());

-- 8. PUSH TOKENS TABLE
create table if not exists public.push_tokens (
    user_id uuid references public.profiles(id) on delete cascade primary key,
    fcm_token text not null,
    device_type text default 'android',
    updated_at timestamptz default now()
);

alter table public.push_tokens enable row level security;

create policy "Users can insert or update own push token"
    on public.push_tokens for all
    to authenticated
    using (user_id = auth.uid())
    with check (user_id = auth.uid());

-- 9. CALL SESSIONS TABLE
create table if not exists public.call_sessions (
    id text primary key,
    caller_id uuid references public.profiles(id) on delete cascade,
    callee_id uuid references public.profiles(id) on delete cascade,
    call_type text not null, -- VOICE, VIDEO
    status text default 'CONNECTING',
    duration_seconds int default 0,
    started_at timestamptz default now(),
    ended_at timestamptz
);

alter table public.call_sessions enable row level security;

create policy "Participants can access their call sessions"
    on public.call_sessions for all
    to authenticated
    using (caller_id = auth.uid() or callee_id = auth.uid());

-- 10. CALL SIGNALING TABLE (WebRTC Signaling Exchange)
create table if not exists public.call_signaling (
    id text primary key,
    call_session_id text not null,
    sender_id text not null,
    recipient_id text not null,
    type text not null, -- OFFER, ANSWER, ICE_CANDIDATE, CALL_END, CALL_REJECT
    payload text not null,
    created_at timestamptz default now()
);

alter table public.call_signaling enable row level security;

create policy "Signaling viewable by recipient or sender"
    on public.call_signaling for select
    to authenticated
    using (sender_id = auth.uid()::text or recipient_id = auth.uid()::text);

create policy "Signaling insertable by sender"
    on public.call_signaling for insert
    to authenticated
    with check (sender_id = auth.uid()::text);

-- REALTIME CONFIGURATION (Enable Supabase Realtime for instant synchronization)
alter publication supabase_realtime add table public.messages;
alter publication supabase_realtime add table public.call_signaling;
alter publication supabase_realtime add table public.profiles;
