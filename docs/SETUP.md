# Camiguin Market — setup

## 1. Create the `.env`

Copy `.env.example` to `.env` and fill it. Only the seven public values are
read into `BuildConfig`. `APPWRITE_API_KEY`, Cloudinary secret, OneSignal REST
key and R2 secret are **not** injected into the APK; they belong in Appwrite
Functions and Supabase only.

Rotate every key that has been pasted into a chat before using it.

## 2. Appwrite project

1. Open the project `6b0ac5eb00105ad0844a` at `https://sgp.cloud.appwrite.io`.
2. **Overview → Add platform → Android**. Package name: `com.camiguinmarket.app`.
   SHA-1 is optional for email/password auth.
3. **Auth → Settings**: enable Email/Password sessions. Add
   `https://camiguinmarket.app/verify` and `https://camiguinmarket.app/reset`
   as allowed redirect URLs (or replace them in `AppwriteService.kt` with your
   real deep links).
4. **Databases → camiguin_market_db**. Create each table below. Appwrite 1.8+
   calls them **tables**; older consoles call them collections — the API path
   used by the SDK is the same table/collection ID.

Set **Document security** on every table. Use `ID` as the row ID for
`profiles` and `seller_profiles` (the Appwrite user ID), so `getRow` works.

### Tables and attributes

| Table ID | Attributes |
|---|---|
| `profiles` | `userId` string, `displayName` string, `email` string, `phone` string, `address` string, `role` string (buyer/seller/admin) |
| `seller_profiles` | `userId` string, `storeName` string, `pickupLabel` string, `latitude` float, `longitude` float, `pickupNotes` string, `status` string |
| `categories` | `name` string, `icon` string, `sortOrder` integer |
| `products` | `sellerId` string, `sellerName` string, `title` string, `description` string, `price` float, `categoryId` string, `categoryName` string, `stock` integer, `images` string[] (max 5), `expiryAt` string, `status` string, `pickupLabel` string, `cleanupHold` boolean |
| `product_media` | `productId` string, `url` string, `publicId` string, `type` string, `width` integer, `height` integer, `sortOrder` integer |
| `cart_items` | `buyerId` string, `productId` string, `title` string, `price` float, `quantity` integer, `image` string, `stock` integer, `sellerId` string |
| `orders` | `buyerId` string, `sellerId` string, `sellerName` string, `total` float, `status` string, `paymentMethod` string, `paymentStatus` string, `pickupLabel` string, `itemCount` integer, `dispute` boolean |
| `order_items` | `orderId` string, `productId` string, `title` string, `price` float, `quantity` integer, `image` string, `sellerId` string |
| `payments` | `orderId` string, `buyerId` string, `method` string, `reference` string, `proofUrl` string, `status` string, `amount` float, `note` string |
| `conversations` | `productId` string, `productTitle` string, `buyerId` string, `sellerId` string, `buyerName` string, `lastMessage` string, `unreadBuyer` integer, `unreadSeller` integer, `updatedAt` string |
| `messages` | `conversationId` string, `senderId` string, `text` string, `imageUrl` string, `seen` boolean |
| `notifications` | `userId` string, `title` string, `body` string, `type` string, `read` boolean |
| `reports` | `reporterId` string, `targetType` string, `targetId` string, `reason` string, `details` string, `status` string |
| `announcements` | `title` string, `body` string, `active` boolean |
| `cleanup_jobs` | `productId` string, `sellerId` string, `eligibleAt` string, `graceEndsAt` string, `status` string |
| `cleanup_history` | `mode` string, `requested` integer, `deleted` integer, `protected` integer, `createdAt` string |
| `admin_audit_logs` | `actorId` string, `action` string, `target` string, `details` string, `createdAt` string |

### Indexes

- `products`: `status`, `categoryId`, `sellerId`, `expiryAt`
- `cart_items`: `buyerId`, `productId`, compound `buyerId + productId`
- `orders`: `buyerId`, `sellerId`, `status`
- `order_items`: `orderId`, `productId`
- `payments`: `orderId`
- `conversations`: `buyerId`, `sellerId`, `productId`
- `messages`: `conversationId`
- `notifications`: `userId`
- `reports`: `status`
- `cleanup_jobs`: `status`, `graceEndsAt`

### Permissions

Recommended row permissions:

- `profiles`, `cart_items`, `notifications`: read/update/delete `user:<userId>`;
  create `users`.
- `seller_profiles`: read `any`; create/update `user:<userId>`; admin via label.
- `categories`, `announcements`: read `any`; create/update/delete `label:admin`.
- `products`: read `any`; create `users`; update/delete `user:<sellerId>` and
  `label:admin`.
- `orders`: read `user:<buyerId>`, `user:<sellerId>`, `label:admin`; create
  `users`; update `user:<sellerId>`, `label:admin`.
- `order_items`, `payments`: same participant rule; payments update only
  seller/admin (manual verification).
- `conversations`, `messages`: read `user:<buyerId>` / `user:<sellerId>`.
  Because Appwrite row permissions cannot join a parent row, the safest
  production pattern is to move message reads/writes into an Appwrite Function
  that checks conversation membership. The app works with participant
  permissions when the buyer/seller IDs are stored on each message.
- `reports`: create `users`; read/update `label:admin`.
- `cleanup_jobs`, `cleanup_history`, `admin_audit_logs`: `label:admin` only;
  server functions use the API key.

Create an `admin` label on trusted Appwrite users (Auth → Users → Labels).
The `admin-action` Function checks this label; the app never grants admin.

## 3. Appwrite Functions

Create five Functions with Node.js 20, entrypoint `src/main.js`, and upload
`functions/`. Set `CAMIGUIN_FUNCTION` and the server environment variables
listed in `functions/README.md` (`admin-action`, `storage-monitor`,
`data-cleanup`, `order-actions`, `send-notification`). Schedule `data-cleanup`
daily at 02:00.

## 4. Cloudinary

1. Cloud name `ubezsbu4`.
2. **Settings → Upload → Upload presets → Add upload preset**.
3. Signing mode: **Unsigned**.
4. Folder: `camiguin-market/products`.
5. Incoming transformation: `c_limit,w_1200,h_1200,q_auto,f_auto`.
6. Put the preset name in `.env` as `CLOUDINARY_UPLOAD_PRESET`.

Never use the API secret in the Android app.

## 5. OneSignal

1. Create an Android app in OneSignal with the package
   `com.camiguinmarket.app`.
2. Put the OneSignal App ID in `.env` as `ONESIGNAL_APP_ID`.
3. Keep the REST API key in the `send-notification` Function only.
4. The app calls `OneSignal.login(appwriteUserId)`, so
   `include_aliases.external_id` targets the Appwrite user.
5. Create notification channels `orders` and `chat` if you want separate
   Android channels; the manifest already declares notification permission.

## 6. Cloudflare R2

1. Bucket `online-market-files`.
2. Create an R2 API token scoped to that bucket.
3. Put the account ID, access key, secret and bucket in the Function env.
4. `R2_PUBLIC_BASE_URL` is optional and only used for public media links.
5. R2 is for originals, videos and large files; do not duplicate Cloudinary
   product photos there.

## 7. Run the app

```bash
# from the repo root
cp .env.example .env      # fill it
gradle :app:assembleDebug # or open in Android Studio and press Run
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## 8. What still needs dashboard testing

The source is complete, but these need a real device and the Appwrite tables
above before they can be called “working”: email verification deep links,
OneSignal delivery, Cloudinary unsigned uploads, OSMDroid tiles, Appwrite
permissions for conversations/messages, and the five Functions.
