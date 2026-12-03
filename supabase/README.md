# Optional Supabase cron / history

This folder is **only** the separate storage-cleanup scheduler and history.
Appwrite remains the marketplace backend.

1. Create a Supabase project.
2. Run `supabase/schema.sql` in the SQL editor.
3. `supabase functions deploy cleanup-cron --no-verify-jwt`
4. Add Edge Function secrets:
   - `APPWRITE_ENDPOINT`
   - `APPWRITE_PROJECT_ID`
   - `APPWRITE_API_KEY` (server key, rotate the leaked one)
   - `APPWRITE_CLEANUP_FUNCTION_ID=data-cleanup`
   - `SUPABASE_URL`
   - `SUPABASE_SERVICE_ROLE_KEY`
   - `CRON_SECRET`
5. Schedule the function daily from Supabase Cron and send
   `x-cron-secret: <CRON_SECRET>`.

The Android app does not call Supabase. It calls the Appwrite `data-cleanup`
Function; this cron bridge simply triggers the same server-side cleanup and
keeps a separate audit trail.
