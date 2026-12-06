import { getFirestore } from "firebase-admin/firestore";
import { HttpsError } from "firebase-functions/v2/https";

export const USERS = "users";
export const GRPC_NOT_FOUND = 5;

export interface CallRequest {
  data?: Record<string, unknown> | null;
  auth?: { uid: string };
}

export async function requireTrainer(uid: string | undefined): Promise<string> {
  if (uid === undefined) {
    throw new HttpsError("unauthenticated", "Sign in required");
  }
  const user = await getFirestore().collection(USERS).doc(uid).get();
  if (user.get("role") !== "TRAINER") {
    throw new HttpsError("permission-denied", "Only a trainer can do this");
  }
  return uid;
}

export function hasErrorCode(error: unknown, code: string | number): boolean {
  return typeof error === "object" && error !== null && "code" in error && error.code === code;
}