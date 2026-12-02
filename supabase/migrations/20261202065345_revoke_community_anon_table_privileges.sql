-- Supabase projects commonly grant broad table privileges to anon through
-- default grants. Community rows contain private member availability, leave
-- reasons, and organization details, so explicitly remove those grants.
-- Authenticated access remains governed by the table-specific RLS policies.
revoke all privileges on table
    public.church_profiles,
    public.church_service_schedules,
    public.church_announcements,
    public.member_availability_blocks,
    public.member_leave_requests,
    public.church_events,
    public.church_event_rsvps
from public, anon;
