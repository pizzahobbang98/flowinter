import type {
  PendingHRWorkItem,
  PendingHRWorkItemsResponse,
} from "@/types/pending-hr-work-item";

function isPendingHRWorkItem(value: unknown): value is PendingHRWorkItem {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const workItem = value as Record<string, unknown>;
  return (
    typeof workItem.id === "string" &&
    typeof workItem.type === "string" &&
    workItem.status === "PENDING"
  );
}

export async function getPendingHRWorkItems(
  applicationId: string,
): Promise<PendingHRWorkItemsResponse> {
  const response = await fetch(
    `/api/applications/${encodeURIComponent(applicationId)}/work-items`,
  );

  if (!response.ok) {
    throw new Error("Pending HR work items could not be loaded.");
  }

  const payload: unknown = await response.json();
  if (typeof payload !== "object" || payload === null) {
    throw new Error("Pending HR work item response has an unexpected format.");
  }

  const workItems = (payload as Record<string, unknown>).workItems;
  if (!Array.isArray(workItems) || !workItems.every(isPendingHRWorkItem)) {
    throw new Error("Pending HR work item response has an unexpected format.");
  }

  return { workItems };
}
