import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

export const webDir = resolve(dirname(fileURLToPath(import.meta.url)), "..");
export const repoDir = resolve(webDir, "..");
export const data = JSON.parse(readFileSync(resolve(webDir, "data/data.json"), "utf8"));
export const readRepo = (p) => readFileSync(resolve(repoDir, p), "utf8");
