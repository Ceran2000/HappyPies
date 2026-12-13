import { initializeApp } from "firebase-admin/app";

initializeApp();

export { deleteAccount, deleteClient } from "./clients.js";
export { acceptInvitation, getInvitation, inviteClient, resendInvitation } from "./invitations.js";
export { cleanUpMaterialMedia, cleanUpOrphanedMedia, cleanUpReportMedia } from "./media.js";