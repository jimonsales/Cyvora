const textEncoder = new TextEncoder();
const textDecoder = new TextDecoder("utf-8", { fatal: true });

function toArrayBuffer(bytes: Uint8Array): ArrayBuffer {
  const buffer = new ArrayBuffer(bytes.byteLength);
  new Uint8Array(buffer).set(bytes);
  return buffer;
}

function decodeBase64Url(value: string): Uint8Array {
  if (!/^[A-Za-z0-9_-]+$/.test(value)) {
    throw new Error("PUSH_TOKEN_ENCRYPTION_KEY_INVALID");
  }
  const base64 = value.replace(/-/g, "+").replace(/_/g, "/");
  const decoded = atob(base64 + "=".repeat((4 - base64.length % 4) % 4));
  return Uint8Array.from(decoded, (character) => character.charCodeAt(0));
}

function encodeBase64Url(value: Uint8Array): string {
  let binary = "";
  for (const byte of value) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

async function importEncryptionKey(value: string, usage: KeyUsage[]) {
  const rawKey = decodeBase64Url(value);
  if (rawKey.length !== 32) {
    throw new Error("PUSH_TOKEN_ENCRYPTION_KEY_INVALID");
  }
  return await crypto.subtle.importKey(
    "raw",
    toArrayBuffer(rawKey),
    { name: "AES-GCM" },
    false,
    usage,
  );
}

export async function encryptPushToken(
  token: string,
  encryptionKey: string,
): Promise<{ ciphertext: string; nonce: string }> {
  const key = await importEncryptionKey(encryptionKey, ["encrypt"]);
  const nonce = crypto.getRandomValues(new Uint8Array(12));
  const ciphertext = await crypto.subtle.encrypt(
    { name: "AES-GCM", iv: toArrayBuffer(nonce) },
    key,
    textEncoder.encode(token),
  );
  return {
    ciphertext: encodeBase64Url(new Uint8Array(ciphertext)),
    nonce: encodeBase64Url(nonce),
  };
}

export async function decryptPushToken(
  ciphertext: string,
  nonce: string,
  encryptionKey: string,
): Promise<string> {
  const key = await importEncryptionKey(encryptionKey, ["decrypt"]);
  const ciphertextBytes = decodeBase64Url(ciphertext);
  const nonceBytes = decodeBase64Url(nonce);
  if (ciphertextBytes.length < 17 || nonceBytes.length !== 12) {
    throw new Error("PUSH_TOKEN_CIPHERTEXT_INVALID");
  }
  try {
    const plaintext = await crypto.subtle.decrypt(
      { name: "AES-GCM", iv: toArrayBuffer(nonceBytes) },
      key,
      toArrayBuffer(ciphertextBytes),
    );
    return textDecoder.decode(plaintext);
  } catch {
    throw new Error("PUSH_TOKEN_DECRYPT_FAILED");
  }
}
