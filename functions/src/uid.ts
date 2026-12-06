// Stricter than Firebase Auth allows, because the uid becomes a Storage prefix: no "/" or "." can widen it.
const UID = /^[A-Za-z0-9_-]{1,128}$/;

export function isUid(input: unknown): input is string {
  return typeof input === "string" && UID.test(input);
}

export function clientFolderOf(clientId: string): string {
  return `clients/${clientId}/`;
}