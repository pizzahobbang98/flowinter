export type PendingHRWorkItem = {
  id: string;
  type: string;
  status: "PENDING";
};

export type PendingHRWorkItemsResponse = {
  workItems: PendingHRWorkItem[];
};
