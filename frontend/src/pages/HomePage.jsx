export default function HomePage() {
  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="max-w-5xl mx-auto px-6 py-4 flex items-center justify-between">
          <span className="text-xl font-bold tracking-tight text-indigo-700">
            IdeaBridge
          </span>
          <span className="inline-flex items-center rounded-full bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-700 border border-indigo-100">
            Phase 1: Project Setup
          </span>
        </div>
      </header>

      <main className="flex-1 flex items-center justify-center px-6 py-16">
        <section className="max-w-2xl w-full bg-white rounded-2xl border border-slate-200 shadow-sm p-10 text-center">
          <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-slate-900">
            IdeaBridge
          </h1>
          <p className="mt-4 text-lg sm:text-xl font-medium text-indigo-600">
            Connect Ideas. Discover Potential. Build Innovation.
          </p>
          <p className="mt-6 text-sm sm:text-base text-slate-600 leading-relaxed">
            A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform.
          </p>

          <div className="mt-8 pt-6 border-t border-slate-100 flex flex-wrap items-center justify-center gap-3 text-xs text-slate-500">
            <span className="rounded-md bg-slate-100 px-3 py-1.5 font-medium text-slate-700">
              Backend: Java 21 + Spring Boot
            </span>
            <span className="rounded-md bg-slate-100 px-3 py-1.5 font-medium text-slate-700">
              Frontend: React + Vite + Tailwind CSS
            </span>
            <span className="rounded-md bg-slate-100 px-3 py-1.5 font-medium text-slate-700">
              Database: MySQL 8.x
            </span>
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-200 bg-white">
        <div className="max-w-5xl mx-auto px-6 py-4 text-center text-xs text-slate-500">
          IdeaBridge &mdash; Initial Starter Environment (Phase 1)
        </div>
      </footer>
    </div>
  );
}
