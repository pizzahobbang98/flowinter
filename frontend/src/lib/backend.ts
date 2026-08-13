const DEFAULT_BACKEND_BASE_URL = "http://localhost:8080";

export function getBackendBaseUrl(): string {
  return process.env.BACKEND_BASE_URL ?? DEFAULT_BACKEND_BASE_URL;
}
