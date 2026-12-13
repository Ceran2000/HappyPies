type MediaDocument = { media?: { storagePath?: unknown }[] } | undefined;

export function removedStoragePaths(before: MediaDocument, after: MediaDocument): string[] {
  const remaining = new Set(storagePathsOf(after));
  return storagePathsOf(before).filter((path) => !remaining.has(path));
}

export function storagePathsOf(document: MediaDocument): string[] {
  return (document?.media ?? []).flatMap((item) => (typeof item.storagePath === "string" ? [item.storagePath] : []));
}