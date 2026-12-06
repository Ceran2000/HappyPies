import "./options.js";
import { getStorage } from "firebase-admin/storage";
import { onCall } from "firebase-functions/v2/https";
import { clientHandlers } from "./clientHandlers.js";
import { clientFolderOf } from "./uid.js";

const handlers = clientHandlers({
  async deleteClientFiles(clientId) {
    await getStorage().bucket().deleteFiles({ prefix: clientFolderOf(clientId) });
  }
});

export const deleteClient = onCall((request) => handlers.deleteClient(request));

export const deleteAccount = onCall((request) => handlers.deleteAccount(request));