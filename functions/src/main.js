import { Client, Databases, Users, Query, ID } from "node-appwrite";
import { S3Client, ListObjectsV2Command, PutObjectCommand } from "@aws-sdk/client-s3";
import { getSignedUrl } from "@aws-sdk/s3-request-presigner";
import { randomUUID } from "node:crypto";

const json = (data) => JSON.stringify(data);

function client() {
  return new Client()
    .setEndpoint(process.env.APPWRITE_FUNCTION_API_ENDPOINT || process.env.APPWRITE_ENDPOINT)
    .setProject(process.env.APPWRITE_FUNCTION_PROJECT_ID || process.env.APPWRITE_PROJECT_ID)
    .setKey(process.env.APPWRITE_API_KEY);
}

function adminClient() {
  return new Client()
    .setEndpoint(process.env.APPWRITE_FUNCTION_API_ENDPOINT || process.env.APPWRITE_ENDPOINT)
    .setProject(process.env.APPWRITE_FUNCTION_PROJECT_ID || process.env.APPWRITE_PROJECT_ID)
    .setKey(process.env.APPWRITE_API_KEY);
}

const DB = process.env.APPWRITE_DATABASE_ID || "camiguin_market_db";

async function requireAdmin(req, users, log) {
  const userId = req.headers["x-appwrite-user-id"];
  if (!userId) throw new Error("Not authenticated");
  const user = await users.get(userId);
  const labels = user.labels || [];
  const prefRole = user.prefs?.role;
  const isAdmin = labels.includes("admin") || prefRole === "admin";
  if (!isAdmin) {
    log(`Blocked admin action for ${user.email}`);
    throw new Error("Admin role required");
  }
  return user;
}

async function audit(databases, actorId, action, target, details) {
  await databases.createDocument(DB, "admin_audit_logs", ID.unique(), {
    actorId,
    action,
    target,
    details: JSON.stringify(details || {}),
    createdAt: new Date().toISOString(),
  });
}

async function notify(userId, title, body, type) {
  const appId = process.env.ONESIGNAL_APP_ID;
  const key = process.env.ONESIGNAL_REST_API_KEY;
  if (!appId || !key) return { skipped: "OneSignal is not configured" };
  const response = await fetch("https://api.onesignal.com/notifications", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Key ${key}`,
    },
    body: JSON.stringify({
      app_id: appId,
      include_aliases: { external_id: [userId] },
      target_channel: "push",
      headings: { en: title },
      contents: { en: body },
      data: { type },
    }),
  });
  return response.json();
}

async function adminAction(req, res, log, error) {
  const databases = new Databases(adminClient());
  const users = new Users(adminClient());
  const body = req.body ? JSON.parse(req.body) : {};
  const action = body.action;
  const data = body.data || {};
  try {
    const actor = await requireAdmin(req, users, log);
    switch (action) {
      case "suspend_seller":
        await databases.updateDocument(DB, "seller_profiles", data.sellerId, { status: "suspended" });
        await audit(databases, actor.$id, action, data.sellerId, data);
        return res.json({ ok: true, message: "Seller suspended." });
      case "reactivate_seller":
        await databases.updateDocument(DB, "seller_profiles", data.sellerId, { status: "active" });
        await audit(databases, actor.$id, action, data.sellerId, data);
        return res.json({ ok: true, message: "Seller reactivated." });
      case "remove_product":
        await databases.updateDocument(DB, "products", data.productId, { status: "removed" });
        await audit(databases, actor.$id, action, data.productId, data);
        return res.json({ ok: true, message: "Listing removed." });
      case "create_category":
        await databases.createDocument(DB, "categories", ID.unique(), {
          name: data.name,
          icon: "",
          sortOrder: 100,
        });
        await audit(databases, actor.$id, action, data.name, data);
        return res.json({ ok: true, message: "Category created." });
      case "audit_logs": {
        const logs = await databases.listDocuments(DB, "admin_audit_logs", [
          Query.orderDesc("$createdAt"),
          Query.limit(50),
        ]);
        return res.json({ ok: true, message: `${logs.total} audit entries loaded.` });
      }
      default:
        return res.json({ ok: false, message: `Unknown action: ${action}` });
    }
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 403);
  }
}

async function storageMonitor(req, res, log, error) {
  try {
    const cloudName = process.env.CLOUDINARY_CLOUD_NAME;
    const apiKey = process.env.CLOUDINARY_API_KEY;
    const apiSecret = process.env.CLOUDINARY_API_SECRET;
    const stats = [];

    if (cloudName && apiKey && apiSecret) {
      const auth = Buffer.from(`${apiKey}:${apiSecret}`).toString("base64");
      const usage = await fetch(`https://api.cloudinary.com/v1_1/${cloudName}/usage`, {
        headers: { Authorization: `Basic ${auth}` },
      }).then((r) => r.json());
      const usedMb = (usage.storage?.usage || 0) / (1024 * 1024);
      const capacityMb = (usage.storage?.limit || 0) / (1024 * 1024);
      stats.push({
        provider: "Cloudinary",
        usedMb: Number(usedMb.toFixed(2)),
        capacityMb: Number(capacityMb.toFixed(2)),
        creditsUsed: usage.credits?.usage || 0,
        creditsCapacity: usage.credits?.limit || 0,
        refreshedAt: new Date().toISOString(),
      });
    }

    if (process.env.R2_ACCOUNT_ID && process.env.R2_ACCESS_KEY_ID && process.env.R2_SECRET_ACCESS_KEY) {
      const s3 = new S3Client({
        region: "auto",
        endpoint: `https://${process.env.R2_ACCOUNT_ID}.r2.cloudflarestorage.com`,
        credentials: {
          accessKeyId: process.env.R2_ACCESS_KEY_ID,
          secretAccessKey: process.env.R2_SECRET_ACCESS_KEY,
        },
      });
      let bytes = 0;
      let token;
      do {
        const page = await s3.send(
          new ListObjectsV2Command({
            Bucket: process.env.R2_BUCKET || "online-market-files",
            ContinuationToken: token,
          })
        );
        for (const item of page.Contents || []) bytes += item.Size || 0;
        token = page.IsTruncated ? page.NextContinuationToken : undefined;
      } while (token);
      const usedMb = bytes / (1024 * 1024);
      const capacityMb = Number(process.env.R2_CAPACITY_MB || 10240);
      stats.push({
        provider: "Cloudflare R2",
        usedMb: Number(usedMb.toFixed(2)),
        capacityMb,
        creditsUsed: 0,
        creditsCapacity: 0,
        refreshedAt: new Date().toISOString(),
      });
    }

    return res.json(stats);
  } catch (e) {
    error(e.message);
    return res.json({ provider: "error", usedMb: 0, capacityMb: 0, message: e.message }, 500);
  }
}

async function dataCleanup(req, res, log, error) {
  const databases = new Databases(adminClient());
  const body = req.body ? JSON.parse(req.body) : {};
  const mode = body.mode || "preview";
  try {
    if (mode === "preview") {
      const now = new Date().toISOString();
      const expired = await databases.listDocuments(DB, "products", [
        Query.lessThan("expiryAt", now),
        Query.equal("status", "active"),
        Query.limit(100),
      ]);
      const stale = await databases.listDocuments(DB, "products", [
        Query.lessThan("$createdAt", new Date(Date.now() - 30 * 86400000).toISOString()),
        Query.equal("status", "draft"),
        Query.limit(100),
      ]);
      return res.json(
        [...expired.documents, ...stale.documents].map((product) => ({
          id: product.$id,
          type: "product",
          label: product.title,
          eligibleAt: product.expiryAt || product.$createdAt,
        }))
      );
    }

    const ids = Array.isArray(body.ids) ? body.ids : [];
    if (!ids.length) return res.json({ ok: false, message: "Nothing selected." });

    if (mode === "cancel") {
      for (const id of ids) {
        await databases.updateDocument(DB, "products", id, { cleanupHold: true });
      }
      return res.json({ ok: true, message: "Cleanup cancelled for the selected items." });
    }

    let deleted = 0;
    let protectedCount = 0;
    for (const id of ids) {
      const product = await databases.getDocument(DB, "products", id);
      if (product.cleanupHold === true) continue;
      const orderItems = await databases.listDocuments(DB, "order_items", [
        Query.equal("productId", id),
        Query.limit(1),
      ]);
      if (orderItems.total > 0) {
        protectedCount++;
        continue;
      }
      await databases.deleteDocument(DB, "products", id);
      deleted++;
    }
    await databases.createDocument(DB, "cleanup_history", ID.unique(), {
      mode,
      requested: ids.length,
      deleted,
      protected: protectedCount,
      createdAt: new Date().toISOString(),
    });
    return res.json({
      ok: true,
      message: `Cleanup finished: ${deleted} deleted, ${protectedCount} protected.`,
    });
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 500);
  }
}

async function orderActions(req, res, log, error) {
  const databases = new Databases(adminClient());
  const users = new Users(adminClient());
  const body = req.body ? JSON.parse(req.body) : {};
  const userId = req.headers["x-appwrite-user-id"];
  if (!userId) return res.json({ ok: false, message: "Not authenticated" }, 401);

  try {
    const user = await users.get(userId);
    const isAdmin = (user.labels || []).includes("admin") || user.prefs?.role === "admin";

    // Orders are created here, never by the client, so prices and stock are
    // always read from the database instead of the request body.
    if (body.action === "place_order") {
      if (isAdmin) throw new Error("Admins cannot place orders");
      return placeOrder(req, res, databases, userId, body);
    }

    const order = await databases.getDocument(DB, "orders", body.orderId);
    const isSeller = order.sellerId === userId;
    const isBuyer = order.buyerId === userId;
    if (!isAdmin && !isSeller && !isBuyer) throw new Error("Not a participant in this order");

    if (body.action === "verify_payment") {
      if (!isAdmin && !isSeller) throw new Error("Only the seller or an admin can verify payment");
      const payment = await databases.listDocuments(DB, "payments", [
        Query.equal("orderId", body.orderId),
        Query.limit(1),
      ]);
      if (payment.documents[0]) {
        await databases.updateDocument(DB, "payments", payment.documents[0].$id, {
          status: body.approve ? "paid" : "rejected",
          note: body.note || "",
        });
      }
      await databases.updateDocument(DB, "orders", body.orderId, {
        paymentStatus: body.approve ? "paid" : "rejected",
      });
      return res.json({ ok: true, message: body.approve ? "Payment approved." : "Payment rejected." });
    }

    if (body.action === "update_status") {
      const status = body.status;
      const sellerAllowed = ["processing", "ready", "completed", "cancelled"];
      const buyerAllowed = ["cancelled"];
      if (!isAdmin) {
        if (isSeller && !sellerAllowed.includes(status)) throw new Error("Invalid seller status");
        if (isBuyer && !buyerAllowed.includes(status)) throw new Error("Buyers may only cancel");
        if (isBuyer && !["pending", "processing"].includes(order.status)) {
          throw new Error("This order can no longer be cancelled");
        }
      }
      const previous = order.status;
      await databases.updateDocument(DB, "orders", body.orderId, { status });

      // Cancelling returns reserved stock to the seller's listings.
      if (status === "cancelled" && ["pending", "processing"].includes(previous)) {
        const items = await databases.listDocuments(DB, "order_items", [
          Query.equal("orderId", body.orderId),
          Query.limit(100),
        ]);
        for (const item of items.documents) {
          try {
            const product = await databases.getDocument(DB, "products", item.productId);
            await databases.updateDocument(DB, "products", item.productId, {
              stock: (product.stock || 0) + (item.quantity || 0),
            });
          } catch {
            // The listing may already be deleted; stock is then irrelevant.
          }
        }
      }

      const recipient = isBuyer ? order.sellerId : order.buyerId;
      await notify(recipient, "Order update", `Order is now ${status}.`, "order").catch(() => null);
      await databases
        .createDocument(DB, "notifications", ID.unique(), {
          userId: recipient,
          title: "Order update",
          body: `Order is now ${status}.`,
          type: "order",
          read: false,
        })
        .catch(() => null);
      return res.json({ ok: true, message: `Order marked ${status}.` });
    }

    return res.json({ ok: false, message: "Unknown order action" }, 400);
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 403);
  }
}

async function placeOrder(req, res, databases, userId, body) {
  if (!userId) return res.json({ ok: false, message: "Not authenticated" }, 401);
  const items = Array.isArray(body.items) ? body.items : [];
  if (!items.length) return res.json({ ok: false, message: "Your cart is empty." }, 400);

  const paymentMethod = body.paymentMethod === "gcash" ? "gcash" : "cod";
  const gcashReference = String(body.gcashReference || "").trim();
  if (paymentMethod === "gcash" && gcashReference.length < 4) {
    return res.json({ ok: false, message: "Enter the GCash reference number." }, 400);
  }

  // Re-price every line from the products table. Never trust client prices.
  const lines = [];
  for (const item of items) {
    const quantity = Number(item.quantity);
    if (!item.productId || !Number.isInteger(quantity) || quantity < 1) {
      return res.json({ ok: false, message: "One of the order lines is invalid." }, 400);
    }
    const product = await databases.getDocument(DB, "products", item.productId);
    if (product.status !== "active") {
      return res.json({ ok: false, message: `${product.title} is no longer available.` }, 409);
    }
    if ((product.stock || 0) < quantity) {
      return res.json({ ok: false, message: `Only ${product.stock || 0} left of ${product.title}.` }, 409);
    }
    lines.push({ product, quantity });
  }

  const sellerIds = [...new Set(lines.map((line) => line.product.sellerId))];
  if (sellerIds.length > 1) {
    return res.json({ ok: false, message: "Place a separate order for each seller." }, 400);
  }
  const sellerId = sellerIds[0];
  if (sellerId === userId) {
    return res.json({ ok: false, message: "You cannot order your own listing." }, 400);
  }

  const total = lines.reduce((sum, line) => sum + line.product.price * line.quantity, 0);
  const itemCount = lines.reduce((sum, line) => sum + line.quantity, 0);
  const pickupLabel = String(body.pickupLabel || lines[0].product.pickupLabel || "").trim();
  const sellerProfile = await databases
    .getDocument(DB, "seller_profiles", sellerId)
    .catch(() => null);
  const orderId = ID.unique();

  await databases.createDocument(DB, "orders", orderId, {
    buyerId: userId,
    sellerId,
    sellerName: sellerProfile?.storeName || lines[0].product.sellerName || "",
    total: Math.round(total * 100) / 100,
    status: "pending",
    paymentMethod,
    paymentStatus: paymentMethod === "gcash" ? "awaiting_verification" : "unpaid",
    pickupLabel,
    itemCount,
    dispute: false,
  });

  for (const { product, quantity } of lines) {
    await databases.createDocument(DB, "order_items", ID.unique(), {
      orderId,
      productId: product.$id,
      title: product.title,
      price: product.price,
      quantity,
      image: Array.isArray(product.images) ? product.images[0] || "" : "",
      sellerId,
    });
    await databases.updateDocument(DB, "products", product.$id, {
      stock: Math.max(0, (product.stock || 0) - quantity),
    });
  }

  if (paymentMethod === "gcash") {
    await databases.createDocument(DB, "payments", ID.unique(), {
      orderId,
      buyerId: userId,
      method: "gcash",
      reference: gcashReference,
      proofUrl: String(body.proofUrl || ""),
      status: "awaiting_verification",
      amount: Math.round(total * 100) / 100,
      note: "",
    });
  }

  const cart = await databases
    .listDocuments(DB, "cart_items", [Query.equal("buyerId", userId), Query.limit(100)])
    .catch(() => ({ documents: [] }));
  for (const row of cart.documents) {
    if (lines.some((line) => line.product.$id === row.productId)) {
      await databases.deleteDocument(DB, "cart_items", row.$id).catch(() => null);
    }
  }

  const sellerMessage = `New order worth ₱${total.toFixed(2)}`;
  await databases
    .createDocument(DB, "notifications", ID.unique(), {
      userId: sellerId,
      title: "New order",
      body: sellerMessage,
      type: "order",
      read: false,
    })
    .catch(() => null);
  await notify(sellerId, "New order", sellerMessage, "order").catch(() => null);

  return res.json({
    ok: true,
    orderId,
    total: Math.round(total * 100) / 100,
    message: paymentMethod === "gcash" ? "Order placed. Payment is awaiting verification." : "Order placed.",
  });
}

function r2Client() {
  const accountId = process.env.R2_ACCOUNT_ID;
  return new S3Client({
    region: "auto",
    endpoint: `https://${accountId}.r2.cloudflarestorage.com`,
    credentials: {
      accessKeyId: process.env.R2_ACCESS_KEY_ID,
      secretAccessKey: process.env.R2_SECRET_ACCESS_KEY,
    },
  });
}

// Returns a short-lived presigned PUT URL so the bucket keys never reach the APK.
async function storageUpload(req, res, log, error) {
  const userId = req.headers["x-appwrite-user-id"];
  if (!userId) return res.json({ ok: false, message: "Not authenticated" }, 401);
  if (!process.env.R2_ACCOUNT_ID || !process.env.R2_ACCESS_KEY_ID || !process.env.R2_SECRET_ACCESS_KEY) {
    return res.json({ ok: false, message: "R2 is not configured on this deployment." }, 501);
  }

  try {
    const body = req.body ? JSON.parse(req.body) : {};
    const contentType = /^image\/(jpeg|png|webp|gif)$/.test(body.contentType || "")
      ? body.contentType
      : "image/jpeg";
    const folder = ["products", "chat", "payments"].includes(body.folder) ? body.folder : "misc";
    const ext = { "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp", "image/gif": "gif" }[contentType];
    const bucket = process.env.R2_BUCKET || "online-market-files";
    const key = `${folder}/${userId}/${Date.now()}-${randomUUID().slice(0, 8)}.${ext}`;

    const uploadUrl = await getSignedUrl(
      r2Client(),
      new PutObjectCommand({
        Bucket: bucket,
        Key: key,
        ContentType: contentType,
        CacheControl: "public, max-age=31536000, immutable",
      }),
      { expiresIn: 300 }
    );

    const base = (process.env.R2_PUBLIC_BASE_URL || "").replace(/\/$/, "");
    return res.json({
      ok: true,
      key,
      uploadUrl,
      publicUrl: base ? `${base}/${key}` : "",
      expiresIn: 300,
    });
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 500);
  }
}

// Decodes a Google/ORS encoded polyline into [lat, lng] pairs.
function decodePolyline(encoded, precision = 5) {
  const factor = Math.pow(10, precision);
  const points = [];
  let index = 0;
  let lat = 0;
  let lng = 0;
  while (index < encoded.length) {
    let shift = 0;
    let result = 0;
    let byte;
    do {
      byte = encoded.charCodeAt(index++) - 63;
      result |= (byte & 0x1f) << shift;
      shift += 5;
    } while (byte >= 0x20);
    lat += result & 1 ? ~(result >> 1) : result >> 1;

    shift = 0;
    result = 0;
    do {
      byte = encoded.charCodeAt(index++) - 63;
      result |= (byte & 0x1f) << shift;
      shift += 5;
    } while (byte >= 0x20);
    lng += result & 1 ? ~(result >> 1) : result >> 1;

    points.push([lat / factor, lng / factor]);
  }
  return points;
}

function routeGeometry(route) {
  const geometry = route.geometry;
  if (!geometry) return [];
  if (typeof geometry === "string") return decodePolyline(geometry);
  const coords = Array.isArray(geometry) ? geometry : geometry.coordinates;
  if (!Array.isArray(coords)) return [];
  // GeoJSON and ORS use [lng, lat]; the app needs [lat, lng].
  return coords
    .filter((pair) => Array.isArray(pair) && pair.length >= 2)
    .map((pair) => [Number(pair[1]), Number(pair[0])]);
}

function routeSteps(route) {
  const container = route.segments || route.legs || [];
  const steps = [];
  for (const segment of container) {
    for (const step of segment.steps || []) {
      const text = step.instruction || step.name || step.exit_number || "";
      if (text) steps.push(String(text));
    }
  }
  return steps.slice(0, 40);
}

// Secure FreeRoute proxy: the API key stays on the server, never in the APK.
async function routeDirections(req, res, log, error) {
  const apiKey = process.env.FREEROUTE_API_KEY;
  if (!apiKey) return res.json({ ok: false, message: "FreeRoute is not configured on this deployment." }, 501);

  const body = req.body ? JSON.parse(req.body) : {};
  const from = body.from || {};
  const to = body.to || {};
  const valid = (point) =>
    Number.isFinite(point.lat) &&
    Number.isFinite(point.lng) &&
    Math.abs(point.lat) <= 90 &&
    Math.abs(point.lng) <= 180;
  if (!valid(from) || !valid(to)) {
    return res.json({ ok: false, message: "Valid origin and destination coordinates are required." }, 400);
  }
  if (Math.abs(from.lat - to.lat) < 1e-6 && Math.abs(from.lng - to.lng) < 1e-6) {
    return res.json({ ok: false, message: "Origin and destination are the same point." }, 400);
  }

  const profile = ["driving-car", "foot-walking", "cycling-regular"].includes(body.profile)
    ? body.profile
    : "driving-car";
  const base = (process.env.FREEROUTE_BASE_URL || "https://api.maps.freeroute.org").replace(/\/$/, "");

  try {
    const response = await fetch(`${base}/v1/directions/${profile}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-API-Key": apiKey,
        Authorization: `Bearer ${apiKey}`,
      },
      body: JSON.stringify({
        coordinates: [
          [from.lng, from.lat],
          [to.lng, to.lat],
        ],
        instructions: true,
      }),
      signal: AbortSignal.timeout(15000),
    });
    const text = await response.text();
    if (!response.ok) {
      log(`FreeRoute ${response.status}: ${text.slice(0, 300)}`);
      return res.json(
        { ok: false, message: `FreeRoute could not calculate this route (HTTP ${response.status}).` },
        502
      );
    }

    const data = JSON.parse(text);
    const route = (data.routes && data.routes[0]) || data.route || (data.paths && data.paths[0]) || data;
    const summary = route.summary || {};
    const distance = Number(summary.distance ?? route.distance ?? data.distance ?? 0);
    const duration = Number(summary.duration ?? route.duration ?? data.duration ?? 0);
    const points = routeGeometry(route);
    if (!points.length) {
      log("FreeRoute returned a route without usable geometry");
      return res.json(
        { ok: false, message: "FreeRoute returned a route without a geometry we can draw." },
        502
      );
    }
    return res.json({
      ok: true,
      profile,
      provider: "FreeRoute",
      distanceMeters: Math.round(distance),
      durationSeconds: Math.round(duration),
      points,
      steps: routeSteps(route),
    });
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 504);
  }
}

async function sendNotification(req, res, log, error) {
  try {
    const body = req.body ? JSON.parse(req.body) : {};
    if (!body.userId || !body.title) return res.json({ ok: false, message: "userId and title are required." });
    const result = await notify(body.userId, body.title, body.body || "", body.type || "general");
    return res.json({ ok: true, result });
  } catch (e) {
    error(e.message);
    return res.json({ ok: false, message: e.message }, 500);
  }
}

export default async ({ req, res, log, error }) => {
  const name = process.env.CAMIGUIN_FUNCTION || "";
  switch (name) {
    case "admin-action":
      return adminAction(req, res, log, error);
    case "storage-monitor":
      return storageMonitor(req, res, log, error);
    case "data-cleanup":
      return dataCleanup(req, res, log, error);
    case "order-actions":
      return orderActions(req, res, log, error);
    case "send-notification":
      return sendNotification(req, res, log, error);
    case "storage-upload":
      return storageUpload(req, res, log, error);
    case "route-directions":
      return routeDirections(req, res, log, error);
    default:
      return res.json({
        ok: false,
        message:
          "Set CAMIGUIN_FUNCTION to admin-action, storage-monitor, data-cleanup, order-actions, send-notification, storage-upload or route-directions.",
      }, 400);
  }
};
