export function DashboardErrorState() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-[#f5f7fb] px-5">
      <section className="max-w-md rounded-2xl border border-rose-200 bg-white p-8 text-center shadow-sm">
        <p className="text-sm font-semibold uppercase tracking-[0.18em] text-indigo-600">Flowinter</p>
        <h1 className="mt-3 text-2xl font-bold text-slate-950">지원자 운영 현황을 불러오지 못했습니다.</h1>
        <p className="mt-3 text-sm leading-6 text-slate-600">
          현재 지원자 운영 데이터를 불러올 수 없습니다. 서버가 실행 중인지 확인한 뒤 다시 시도해주세요.
        </p>
      </section>
    </main>
  );
}
