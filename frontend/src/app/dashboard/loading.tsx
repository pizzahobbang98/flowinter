export default function DashboardLoading() {
  return (
    <main className="min-h-screen bg-[#f5f7fb] px-5 py-10 sm:px-8 lg:px-12">
      <div className="mx-auto max-w-7xl animate-pulse">
        <div className="h-8 w-52 rounded bg-slate-200" />
        <div className="mt-3 h-5 w-80 rounded bg-slate-200" />
        <div className="mt-10 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[0, 1, 2, 3].map((index) => (
            <div className="h-32 rounded-2xl bg-white" key={index} />
          ))}
        </div>
        <div className="mt-8 h-96 rounded-2xl bg-white" />
      </div>
    </main>
  );
}
