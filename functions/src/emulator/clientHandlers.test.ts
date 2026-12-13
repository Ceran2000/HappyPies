import { beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { clientHandlers } from "../clientHandlers.js";
import { clearEmulators, PROJECT_ID } from "./emulators.js";

const TRAINER = { uid: "trainer-1" };
const OTHER_TRAINER = { uid: "trainer-2" };
const CLIENT = { uid: "client-1" };
const OTHER_CLIENT = { uid: "client-2" };

initializeApp({ projectId: PROJECT_ID });

let deletedFolders: string[] = [];
let filesFail = false;

const handlers = clientHandlers({
  async deleteClientFiles(clientId) {
    if (filesFail) throw new Error("Storage unavailable");
    deletedFolders.push(clientId);
  }
});

beforeEach(async () => {
  await clearEmulators();
  deletedFolders = [];
  filesFail = false;
  const users = getFirestore().collection("users");
  await users.doc(TRAINER.uid).set({ role: "TRAINER", name: "Jan Trener", email: "jan@example.com" });
  await users.doc(OTHER_TRAINER.uid).set({ role: "TRAINER", name: "Ewa Trenerka", email: "ewa@example.com" });
  await users.doc(CLIENT.uid).set({ role: "CLIENT", name: "Klient", email: "klient@example.com", trainerId: TRAINER.uid, dogs: [] });
  await users.doc(OTHER_CLIENT.uid).set({ role: "CLIENT", name: "Inny", email: "inny@example.com", trainerId: TRAINER.uid, dogs: [] });
  await getAuth().createUser({ uid: CLIENT.uid, email: "klient@example.com", password: "password1" });
  await getAuth().createUser({ uid: OTHER_CLIENT.uid, email: "inny@example.com", password: "password1" });
  const reports = getFirestore().collection("reports");
  await reports.doc("report-1").set({ clientId: CLIENT.uid, title: "Spacer" });
  await reports.doc("report-2").set({ clientId: CLIENT.uid, title: "Przywołanie" });
  await reports.doc("report-3").set({ clientId: OTHER_CLIENT.uid, title: "Siad" });
  const materials = getFirestore().collection("materials");
  await materials.doc("material-1").set({ trainerId: TRAINER.uid, clientIds: [CLIENT.uid, OTHER_CLIENT.uid] });
  await materials.doc("material-2").set({ trainerId: TRAINER.uid, clientIds: [OTHER_CLIENT.uid] });
});

test("only a signed-in trainer can delete a client", async () => {
  await assert.rejects(handlers.deleteClient({ data: { clientId: CLIENT.uid } }), { code: "unauthenticated" });
  await assert.rejects(handlers.deleteClient({ data: { clientId: CLIENT.uid }, auth: CLIENT }), { code: "permission-denied" });
  await assertClientIntact();
});

test("malformed client id is rejected", async () => {
  await assert.rejects(handlers.deleteClient({ data: { clientId: "../client-1" }, auth: TRAINER }), { code: "invalid-argument" });
  await assert.rejects(handlers.deleteClient({ data: {}, auth: TRAINER }), { code: "invalid-argument" });
});

test("another trainer's client is not deleted", async () => {
  await assert.rejects(handlers.deleteClient({ data: { clientId: CLIENT.uid }, auth: OTHER_TRAINER }), { code: "permission-denied" });
  await assertClientIntact();
});

test("a trainer cannot be deleted as a client", async () => {
  await assert.rejects(handlers.deleteClient({ data: { clientId: OTHER_TRAINER.uid }, auth: TRAINER }), { code: "permission-denied" });
  assert.ok((await getFirestore().collection("users").doc(OTHER_TRAINER.uid).get()).exists);
});

test("deleting removes the account, the files, the reports, the material access and the profile of that client only", async () => {
  await handlers.deleteClient({ data: { clientId: CLIENT.uid }, auth: TRAINER });

  await assert.rejects(getAuth().getUser(CLIENT.uid), { code: "auth/user-not-found" });
  assert.deepEqual(deletedFolders, [CLIENT.uid]);
  assert.deepEqual(await reportIdsOf(CLIENT.uid), []);
  assert.deepEqual(await materialAccess(), { "material-1": [OTHER_CLIENT.uid], "material-2": [OTHER_CLIENT.uid] });
  assert.equal((await getFirestore().collection("users").doc(CLIENT.uid).get()).exists, false);

  await getAuth().getUser(OTHER_CLIENT.uid);
  assert.deepEqual(await reportIdsOf(OTHER_CLIENT.uid), ["report-3"]);
});

test("deleting a client that no longer exists succeeds without touching anything", async () => {
  await handlers.deleteClient({ data: { clientId: "missing-client" }, auth: TRAINER });
  assert.deepEqual(deletedFolders, []);
});

test("retry after a failure in the middle finishes the deletion", async () => {
  filesFail = true;
  await assert.rejects(handlers.deleteClient({ data: { clientId: CLIENT.uid }, auth: TRAINER }), /Storage unavailable/);
  await assert.rejects(getAuth().getUser(CLIENT.uid), { code: "auth/user-not-found" });
  assert.ok((await getFirestore().collection("users").doc(CLIENT.uid).get()).exists);

  filesFail = false;
  await handlers.deleteClient({ data: { clientId: CLIENT.uid }, auth: TRAINER });

  assert.deepEqual(deletedFolders, [CLIENT.uid]);
  assert.deepEqual(await reportIdsOf(CLIENT.uid), []);
  assert.equal((await getFirestore().collection("users").doc(CLIENT.uid).get()).exists, false);
});

test("only a signed-in client can delete their account", async () => {
  await assert.rejects(handlers.deleteAccount({ data: {} }), { code: "unauthenticated" });
  await assert.rejects(handlers.deleteAccount({ data: {}, auth: TRAINER }), { code: "permission-denied" });
  assert.ok((await getFirestore().collection("users").doc(TRAINER.uid).get()).exists);
  await assertClientIntact();
});

test("a client deleting their account removes only their account, files, reports, material access and profile", async () => {
  await handlers.deleteAccount({ data: {}, auth: CLIENT });

  await assert.rejects(getAuth().getUser(CLIENT.uid), { code: "auth/user-not-found" });
  assert.deepEqual(deletedFolders, [CLIENT.uid]);
  assert.deepEqual(await reportIdsOf(CLIENT.uid), []);
  assert.deepEqual(await materialAccess(), { "material-1": [OTHER_CLIENT.uid], "material-2": [OTHER_CLIENT.uid] });
  assert.equal((await getFirestore().collection("users").doc(CLIENT.uid).get()).exists, false);

  await getAuth().getUser(OTHER_CLIENT.uid);
  assert.deepEqual(await reportIdsOf(OTHER_CLIENT.uid), ["report-3"]);
});

test("deleting an account that no longer exists succeeds without touching anything else", async () => {
  await handlers.deleteAccount({ data: {}, auth: { uid: "missing-client" } });
  assert.deepEqual(deletedFolders, []);
  await assertClientIntact();
});

async function assertClientIntact(): Promise<void> {
  await getAuth().getUser(CLIENT.uid);
  assert.deepEqual(deletedFolders, []);
  assert.deepEqual(await reportIdsOf(CLIENT.uid), ["report-1", "report-2"]);
  assert.deepEqual((await materialAccess())["material-1"], [CLIENT.uid, OTHER_CLIENT.uid]);
  assert.ok((await getFirestore().collection("users").doc(CLIENT.uid).get()).exists);
}

async function reportIdsOf(clientId: string): Promise<string[]> {
  const reports = await getFirestore().collection("reports").where("clientId", "==", clientId).get();
  return reports.docs.map((report) => report.id).sort();
}

async function materialAccess(): Promise<Record<string, string[]>> {
  const materials = await getFirestore().collection("materials").get();
  return Object.fromEntries(materials.docs.map((material) => [material.id, material.get("clientIds")]));
}