# Camiguin Market Appwrite Functions

One codebase, five Appwrite Functions. Create each function in the Appwrite
Console, upload this folder, and set its environment variable
`CAMIGUIN_FUNCTION` to the matching name.

| Function | `CAMIGUIN_FUNCTION` | Purpose |
|---|---|---|
| Admin actions | `admin-action` | Suspend/reactivate sellers, remove listings, create categories, audit logs. Checks the caller's Appwrite `admin` label server-side. |
| Storage monitor | `storage-monitor` | Reads Cloudinary usage and lists R2 objects to sum storage. Returns the JSON array the app expects. |
| Cleanup | `data-cleanup` | Preview, execute or cancel cleanup. Skips records linked to orders. Records `cleanup_history`. |
| Order actions | `order-actions` | Seller/admin payment verification and status changes; buyers may only cancel eligible orders. |
| Notifications | `send-notification` | Sends a OneSignal push to an Appwrite user ID through `include_aliases.external_id`. |

## Required function environment variables

Set these in **Appwrite → Functions → your function → Settings → Environment variables**.
Never put them in the Android app.

```
APPWRITE_ENDPOINT=https://sgp.cloud.appwrite.io/v1
APPWRITE_PROJECT_ID=6b0ac5eb00105ad0844a
APPWRITE_API_KEY=<server API key — rotate the leaked one>
APPWRITE_DATABASE_ID=camiguin_market_db
CAMIGUIN_FUNCTION=admin-action # or storage-monitor / data-cleanup / order-actions / send-notification
ONESIGNAL_APP_ID=<app id>
ONESIGNAL_REST_API_KEY=<server REST key — rotate the leaked one>
CLOUDINARY_CLOUD_NAME=ubezsbu4
CLOUDINARY_API_KEY=<key>
CLOUDINARY_API_SECRET=<secret — rotate the leaked one>
R2_ACCOUNT_ID=<account id>
R2_ACCESS_KEY_ID=<access key>
R2_SECRET_ACCESS_KEY=<secret key>
R2_BUCKET=online-market-files
R2_CAPACITY_MB=10240
```

## Deploy

```bash
cd functions
npm install
# In the Appwrite Console, create five Functions with runtime Node.js 20,
# entrypoint `src/main.js`, and paste this folder.
```

A daily schedule belongs on the `data-cleanup` Function. Create it under
**Functions → data-cleanup → Settings → Schedule** with the cron
`0 2 * * *` (02:00 daily). The function is server-side and uses the admin
API key, so it must not be exposed to clients.
