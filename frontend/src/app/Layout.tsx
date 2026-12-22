import { Link, Outlet, ScrollRestoration } from 'react-router'

export function Layout() {
  return (
    <>
      <header className="border-line bg-surface border-b">
        <div className="mx-auto flex h-14 max-w-6xl items-center px-6">
          <Link to="/" className="text-base font-bold">
            상담 이력 관리
          </Link>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-6 py-8">
        <Outlet />
      </main>
      <ScrollRestoration />
    </>
  )
}
