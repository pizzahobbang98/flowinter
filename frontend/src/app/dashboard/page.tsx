import { Dashboard } from "@/components/dashboard/dashboard";
import { DashboardErrorState } from "@/components/dashboard/dashboard-error-state";
import { getApplicationOperations } from "@/lib/application-operations";

export default async function DashboardPage() {
  const result = await getApplicationOperations()
    .then((applications) => ({ applications, hasError: false }))
    .catch(() => ({ applications: [], hasError: true }));

  return result.hasError ? (
    <DashboardErrorState />
  ) : (
    <Dashboard applications={result.applications} />
  );
}
