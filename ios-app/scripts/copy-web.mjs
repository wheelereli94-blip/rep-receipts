// Copies the web app (../web) into www/ for the iPhone build, leaving out tests and build scripts.
import { cpSync, rmSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const src = join(here, "..", "..", "web");
const out = join(here, "..", "www");
const skip = new Set(["test", "scripts", "package.json", "README.md", "node_modules"]);

rmSync(out, { recursive: true, force: true });
mkdirSync(out, { recursive: true });
cpSync(src, out, {
  recursive: true,
  filter: (p) => !skip.has(p.slice(src.length + 1).split(/[\\/]/)[0]),
});
console.log("Copied web app to", out);
