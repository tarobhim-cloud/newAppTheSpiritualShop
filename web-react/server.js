import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const DIST_DIR = path.resolve(__dirname, "dist");
const INDEX_FILE = path.join(DIST_DIR, "index.html");

const PORT = Number.parseInt(process.env.PORT || "3000", 10) || 3000;
const HOST = process.env.HOST || "0.0.0.0";

const MIME_TYPES = {
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".mjs": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".gif": "image/gif",
  ".svg": "image/svg+xml",
  ".ico": "image/x-icon",
  ".woff": "font/woff",
  ".woff2": "font/woff2",
  ".ttf": "font/ttf",
  ".mp3": "audio/mpeg",
  ".mpeg": "audio/mpeg",
  ".wav": "audio/wav",
  ".txt": "text/plain; charset=utf-8",
  ".xml": "application/xml; charset=utf-8",
  ".webmanifest": "application/manifest+json; charset=utf-8",
};

function getCacheHeader(filePath) {
  const ext = path.extname(filePath).toLowerCase();
  if (ext === ".html") return "no-cache";
  if (ext === ".js" || ext === ".mjs" || ext === ".css" || ext === ".woff2") {
    return "public, max-age=31536000, immutable";
  }
  return "public, max-age=86400";
}

function sendFile(req, res, filePath, statusCode = 200) {
  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || "application/octet-stream";

  fs.stat(filePath, (err, stats) => {
    if (err || !stats.isFile()) {
      res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
      res.end("Not Found");
      return;
    }

    res.writeHead(statusCode, {
      "Content-Type": contentType,
      "Content-Length": stats.size,
      "Cache-Control": getCacheHeader(filePath),
      "X-Content-Type-Options": "nosniff",
    });

    if (req.method === "HEAD") {
      res.end();
      return;
    }

    const stream = fs.createReadStream(filePath);
    stream.on("error", () => {
      if (!res.headersSent) {
        res.writeHead(500, { "Content-Type": "text/plain; charset=utf-8" });
      }
      res.end("Internal Server Error");
    });
    stream.pipe(res);
  });
}

function resolveDistPath(urlPath) {
  let decoded;
  try {
    decoded = decodeURIComponent(urlPath);
  } catch {
    return null;
  }

  // Handle nested SPA routes requesting relative ./assets/...
  const assetMarker = decoded.indexOf("/assets/");
  const normalizedInput = assetMarker > 0 ? decoded.slice(assetMarker) : decoded;
  const candidate = path.resolve(DIST_DIR, "." + (normalizedInput.startsWith("/") ? normalizedInput : `/${normalizedInput}`));

  if (candidate !== DIST_DIR && !candidate.startsWith(DIST_DIR + path.sep)) {
    return null;
  }
  return candidate;
}

const server = http.createServer((req, res) => {
  const method = req.method || "GET";
  if (method !== "GET" && method !== "HEAD") {
    res.writeHead(405, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Method Not Allowed");
    return;
  }

  let pathname = "/";
  try {
    const parsed = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
    pathname = parsed.pathname || "/";
  } catch {
    res.writeHead(400, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Bad Request");
    return;
  }

  if (pathname === "/health" || pathname === "/healthz") {
    const ok = fs.existsSync(INDEX_FILE);
    const body = JSON.stringify({ status: ok ? "ok" : "missing_build", service: "the-spiritual-shop-web" });
    res.writeHead(ok ? 200 : 503, {
      "Content-Type": "application/json; charset=utf-8",
      "Content-Length": Buffer.byteLength(body),
      "Cache-Control": "no-store",
    });
    res.end(method === "HEAD" ? undefined : body);
    return;
  }

  const targetPath = resolveDistPath(pathname);
  if (!targetPath) {
    res.writeHead(400, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Bad Request");
    return;
  }

  fs.stat(targetPath, (err, stats) => {
    if (!err && stats.isFile()) {
      sendFile(req, res, targetPath, 200);
      return;
    }

    // Do not fall back to index.html for missing static files under /assets/
    if (pathname.includes("/assets/") && path.extname(pathname)) {
      res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
      res.end("Asset Not Found");
      return;
    }

    if (fs.existsSync(INDEX_FILE)) {
      sendFile(req, res, INDEX_FILE, 200);
      return;
    }

    res.writeHead(503, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Production build missing. Run `npm run build` first.");
  });
});

server.listen(PORT, HOST, () => {
  console.log(`The Spiritual Shop web server listening on http://${HOST}:${PORT}`);
  if (!fs.existsSync(INDEX_FILE)) {
    console.warn("WARNING: web-react/dist/index.html not found. Run `npm run build` to generate it.");
  }
});

for (const signal of ["SIGTERM", "SIGINT"]) {
  process.on(signal, () => {
    server.close(() => process.exit(0));
    setTimeout(() => process.exit(0), 5000).unref();
  });
}
