export type StoredFile = { path: string; createdAt: Date };

export function orphanCandidates(
  files: StoredFile[],
  ownerOf: (path: string) => string | undefined,
  now: Date,
  minAgeMs: number
): Map<string, string[]> {
  const candidates = new Map<string, string[]>();
  for (const file of files) {
    const owner = ownerOf(file.path);
    if (owner === undefined || now.getTime() - file.createdAt.getTime() < minAgeMs) continue;
    candidates.set(owner, [...(candidates.get(owner) ?? []), file.path]);
  }
  return candidates;
}

export function orphansOf(candidates: string[], referencedPaths: Set<string>): string[] {
  return candidates.filter((path) => !referencedPaths.has(path));
}