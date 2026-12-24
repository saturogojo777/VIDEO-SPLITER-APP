// Copies static app files + ffmpeg.wasm runtime into dist/ for Vercel deployment.
import { cp, mkdir, copyFile } from "node:fs/promises";
import { existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const site = path.dirname(fileURLToPath(import.meta.url));
const repo = path.resolve(site, "..");
const dist = path.join(site, "dist");

await mkdir(dist, { recursive: true });
for (const file of ["index.html", "styles.css", "app.js"]) {
  await copyFile(path.join(site, file), path.join(dist, file));
}
await cp(path.join(site, "node_modules/@ffmpeg/ffmpeg/dist/esm"), path.join(dist, "vendor/ffmpeg"), { recursive: true });
await mkdir(path.join(dist, "vendor/core"), { recursive: true });
// ESM core exports `default`, so @ffmpeg/ffmpeg's module worker can `import()` it.
await copyFile(
  path.join(site, "node_modules/@ffmpeg/core/dist/esm/ffmpeg-core.js"),
  path.join(dist, "vendor/core/ffmpeg-core.js"),
);
await copyFile(
  path.join(site, "node_modules/@ffmpeg/core/dist/umd/ffmpeg-core.wasm"),
  path.join(dist, "vendor/core/ffmpeg-core.wasm"),
);
const showcase = path.join(repo, "preview/VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html");
if (existsSync(showcase)) {
  await copyFile(showcase, path.join(dist, "showcase.html"));
}
console.log("Built site/dist with ffmpeg.wasm runtime.");
