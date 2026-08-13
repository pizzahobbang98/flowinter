export function DashboardErrorState() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-[#f5f7fb] px-5">
      <section className="max-w-md rounded-2xl border border-rose-200 bg-white p-8 text-center shadow-sm">
        <p className="text-sm font-semibold uppercase tracking-[0.18em] text-indigo-600">Flowinter</p>
        <h1 className="mt-3 text-2xl font-bold text-slate-950">Unable to load the operations queue</h1>
        <p className="mt-3 text-sm leading-6 text-slate-600">
          The current application data is temporarily unavailable. Check that the backend is running and try again.
        </p>
      </section>
    </main>
  );
}
