import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { logger } from "firebase-functions";
import { HttpsError } from "firebase-functions/v2/https";
import { CallRequest, hasErrorCode, requireTrainer, USERS } from "./callable.js";
import { isUid } from "./uid.js";

const REPORTS = "reports";
const MATERIALS = "materials";

export interface ClientDependencies {
  deleteClientFiles(clientId: string): Promise<void>;
}

export function clientHandlers(dependencies: ClientDependencies) {
  return {
    // Order: access first, the profile last, so a retry after a partial failure still passes the ownership check.
    async deleteClient(request: CallRequest) {
      const trainerId = await requireTrainer(request.auth?.uid);
      const clientId = request.data?.clientId;
      if (!isUid(clientId)) {
        throw new HttpsError("invalid-argument", "Invalid clientId");
      }
      const profile = getFirestore().collection(USERS).doc(clientId);
      const client = await profile.get();
      if (!client.exists) {
        logger.info(`Client ${clientId} is already deleted`, { trainerId });
        return {};
      }
      if (client.get("role") !== "CLIENT" || client.get("trainerId") !== trainerId) {
        throw new HttpsError("permission-denied", "Not a client of this trainer");
      }

      const reportCount = await deleteClientData(clientId);
      logger.info(`Trainer ${trainerId} deleted client ${clientId}`, { reportCount });
      return {};
    },

    async deleteAccount(request: CallRequest) {
      const clientId = request.auth?.uid;
      if (clientId === undefined) {
        throw new HttpsError("unauthenticated", "Sign in required");
      }
      const client = await getFirestore().collection(USERS).doc(clientId).get();
      if (!client.exists) {
        logger.info(`Account ${clientId} is already deleted`);
        return {};
      }
      if (client.get("role") !== "CLIENT") {
        throw new HttpsError("permission-denied", "Only a client can delete their account");
      }

      const reportCount = await deleteClientData(clientId);
      logger.info(`Client ${clientId} deleted their account`, { reportCount });
      return {};
    }
  };

  async function deleteClientData(clientId: string): Promise<number> {
    await deleteAuthUser(clientId);
    await dependencies.deleteClientFiles(clientId);
    const reportCount = await deleteReports(clientId);
    await removeMaterialAccess(clientId);
    await getFirestore().collection(USERS).doc(clientId).delete();
    return reportCount;
  }
}

async function deleteAuthUser(uid: string): Promise<void> {
  try {
    await getAuth().deleteUser(uid);
  } catch (error) {
    if (!hasErrorCode(error, "auth/user-not-found")) throw error;
  }
}

async function deleteReports(clientId: string): Promise<number> {
  const reports = await getFirestore().collection(REPORTS).where("clientId", "==", clientId).get();
  const writer = getFirestore().bulkWriter();
  // Awaited together with close(), so a failed delete is handled instead of an unhandled rejection killing the instance.
  const deletes = reports.docs.map((report) => writer.delete(report.ref));
  await Promise.all([...deletes, writer.close()]);
  return reports.size;
}

async function removeMaterialAccess(clientId: string): Promise<void> {
  const materials = await getFirestore().collection(MATERIALS).where("clientIds", "array-contains", clientId).get();
  const writer = getFirestore().bulkWriter();
  const updates = materials.docs.map((material) => writer.update(material.ref, { clientIds: FieldValue.arrayRemove(clientId) }));
  await Promise.all([...updates, writer.close()]);
}