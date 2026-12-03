// Optional scheduled bridge. Appwrite remains the marketplace backend.
// Deploy with: supabase functions deploy cleanup-cron --no-verify-jwt
// Schedule it daily from Supabase Cron and send the CRON_SECRET header.
//
// Required Supabase secrets:
//   APPWRITE_ENDPOINT, APPWRITE_PROJECT_ID, APPWRITE_API_KEY
//   SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, CRON_SECRET

Deno.serve(async (req) => {
  if (req.headers.get("x-cron-secret") !== Deno.env.get("CRON_SECRET")) {
    return Response.json({ ok: false, message: "Unauthorized" }, { status: 401 });
  }

  const appwriteEndpoint = Deno.env.get("APPWRITE_ENDPOINT")!;
  const projectId = Deno.env.get("APPWRITE_PROJECT_ID")!;
  const apiKey = Deno.env.get("APPWRITE_API_KEY")!;
  const functionId = Deno.env.get("APPWRITE_CLEANUP_FUNCTION_ID") || "data-cleanup";

  const execution = await fetch(
    `${appwriteEndpoint}/functions/${functionId}/executions`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Appwrite-Project": projectId,
        "X-Appwrite-Key": apiKey,
      },
      body: JSON.stringify({ body: JSON.stringify({ mode: "execute" }) }),
    },
  );

  const executionBody = await execution.json();
  const raw = executionBody.responseBody || "{}";
  let parsed: Record<string, unknown> = {};
  try {
    parsed = JSON.parse(raw);
  } catch {
    parsed = { raw };
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  await fetch(`${supabaseUrl}/rest/v1/cleanup_runs`, {
    method: "POST",
    headers: {
      apikey: serviceKey,
      Authorization: `Bearer ${serviceKey}`,
      "Content-Type": "application/json",
      Prefer: "return=minimal",
    },
    body: JSON.stringify({
      mode: "execute",
      requested: Number(parsed.requested || 0),
      deleted: Number(parsed.deleted || 0),
      protected: Number(parsed.protected || 0),
      response: parsed,
    }),
  });

  return Response.json({ ok: execution.ok, result: parsed });
});
