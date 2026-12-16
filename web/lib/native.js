// Small bridge to the iPhone app's native features (Capacitor).
// In a normal browser window.Capacitor is missing, so every function here falls back to "not native"
// and app.js keeps using the web APIs.

const cap = () => globalThis.Capacitor;

export function isNativeApp() {
  return Boolean(cap()?.isNativePlatform?.());
}

function plugin(name) {
  return isNativeApp() ? cap().Plugins?.[name] : undefined;
}

function blobToBase64(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result).split(",")[1] || "");
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(blob);
  });
}

// Opens the native share sheet with the scorecard image. Returns true if the sheet was shown.
export async function nativeShareImage(blob, fileName, title, text) {
  const Share = plugin("Share");
  const Filesystem = plugin("Filesystem");
  if (!Share || !Filesystem) return false;
  const data = await blobToBase64(blob);
  const { uri } = await Filesystem.writeFile({ path: fileName, data, directory: "CACHE" });
  await shareOrCancel(Share, { title, text, files: [uri] });
  return true;
}

// Opens the native share sheet with text. Returns true if the sheet was shown.
export async function nativeShareText(title, text) {
  const Share = plugin("Share");
  if (!Share) return false;
  await shareOrCancel(Share, { title, text });
  return true;
}

async function shareOrCancel(Share, options) {
  try {
    await Share.share(options);
  } catch (err) {
    // Closing the share sheet without picking anything is not an error.
    if (!/cancel/i.test(String(err?.message || err))) throw err;
  }
}

// A light tap feel when a vote is cast (iPhone only).
export function tapFeedback() {
  plugin("Haptics")?.impact?.({ style: "LIGHT" }).catch?.(() => {});
}
