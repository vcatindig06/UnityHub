-- These SECURITY DEFINER functions are trigger handlers, not RPC endpoints.
-- Keep their execution privilege unavailable to API roles.
revoke execute on function public.enforce_church_event_capacity()
  from public, anon, authenticated;

revoke execute on function public.offer_next_church_event_waitlist_places()
  from public, anon, authenticated;
