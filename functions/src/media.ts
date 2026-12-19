import "./options.js";
import { getFirestore } from "firebase-admin/firestore";
import { getStorage } from "firebase-admin/storage";
import { logger } from "firebase-functions";
import { onDocumentWritten } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { clientIdOfMediaPath, isMaterialOfTrainer, isMediaOfClient, trainerIdOfMaterialPath } from "./mediaPath.js";
import { orphanCandidates, orphansOf } from "./orphanedMedia.js";
import { removedStoragePaths, storagePathsOf } from "./removedStoragePaths.js";

const ORPHAN_MIN_AGE_MS = 7 * 24 * 60 * 60 * 1000;

type DocumentData = Record<string, unknown> | undefined;

export const cleanUpReportMedia = onDocumentWritten({ document: "reports/{reportId}" }, async (event) => {
  const before = event.data?.before.data();
  await deleteRemovedFiles(`report ${event.params.reportId}`, before, event.data?.after.data(), (path) =>
    isMediaOfClient(path, before?.clientId)
  );
});

export const cleanUpMaterialMedia = onDocumentWritten({ document: "materials/{materialId}" }, async (event) => {
  const before = event.data?.before.data();
  await deleteRemovedFiles(`material ${event.params.materialId}`, before, event.data?.after.data(), (path) =>
    isMaterialOfTrainer(path, before?.trainerId)
  );
});

export const cleanUpOrphanedMedia = onSchedule(
  { schedule: "every monday 03:00", timeZone: "Europe/Warsaw" },
  async () => {
    await deleteOrphans({ prefix: "clients/", ownerOf: clientIdOfMediaPath, collection: "reports", ownerField: "clientId" });
    await deleteOrphans({ prefix: "trainers/", ownerOf: trainerIdOfMaterialPath, collection: "materials", ownerField: "trainerId" });
  }
);

async function deleteRemovedFiles(name: string, before: DocumentData, after: DocumentData, isOwned: (path: string) => boolean) {
  const removed = removedStoragePaths(before, after);
  if (removed.length === 0) return;

  const deletable = removed.filter(isOwned);
  const foreign = removed.filter((path) => !deletable.includes(path));
  if (foreign.length > 0) {
    logger.warn(`The ${name} referenced files outside its owner's folder, not deleted`, { foreign });
  }

  const bucket = getStorage().bucket();
  await Promise.all(deletable.map((path) => bucket.file(path).delete({ ignoreNotFound: true })));
  logger.info(`Deleted ${deletable.length} file(s) of the ${name}`, { deletable });
}

type OrphanSource = {
  prefix: string;
  ownerOf: (path: string) => string | undefined;
  collection: string;
  ownerField: string;
};

async function deleteOrphans({ prefix, ownerOf, collection, ownerField }: OrphanSource) {
  const bucket = getStorage().bucket();
  const [files] = await bucket.getFiles({ prefix });
  const stored = files.map((file) => ({ path: file.name, createdAt: new Date(file.metadata.timeCreated ?? Date.now()) }));
  const candidates = orphanCandidates(stored, ownerOf, new Date(), ORPHAN_MIN_AGE_MS);

  const orphans: string[] = [];
  for (const [owner, paths] of candidates) {
    const documents = await getFirestore().collection(collection).where(ownerField, "==", owner).get();
    const referenced = new Set(documents.docs.flatMap((document) => storagePathsOf(document.data())));
    orphans.push(...orphansOf(paths, referenced));
  }

  await Promise.all(orphans.map((path) => bucket.file(path).delete({ ignoreNotFound: true })));
  const candidateCount = [...candidates.values()].reduce((sum, paths) => sum + paths.length, 0);
  logger.info(`Checked ${files.length} file(s) under ${prefix}, ${candidateCount} older than 7 days, deleted ${orphans.length} orphan(s)`, { orphans });
}