const CLIENT_MEDIA_PATH = /^clients\/([^/]+)\/media\/[^/]+$/;
const TRAINER_MATERIAL_PATH = /^trainers\/([^/]+)\/materials\/[^/]+$/;

export function clientIdOfMediaPath(path: string): string | undefined {
  return CLIENT_MEDIA_PATH.exec(path)?.[1];
}

export function trainerIdOfMaterialPath(path: string): string | undefined {
  return TRAINER_MATERIAL_PATH.exec(path)?.[1];
}

export function isMediaOfClient(path: string, clientId: unknown): boolean {
  return typeof clientId === "string" && clientIdOfMediaPath(path) === clientId;
}

export function isMaterialOfTrainer(path: string, trainerId: unknown): boolean {
  return typeof trainerId === "string" && trainerIdOfMaterialPath(path) === trainerId;
}