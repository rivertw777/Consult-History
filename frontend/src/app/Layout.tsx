import { ChartColumn, MessagesSquare, MessageSquareText } from 'lucide-react'
import { Link, Outlet, ScrollRestoration, useLocation } from 'react-router'

export function Layout() {
  const { pathname } = useLocation()
  const menus = [
    { to: '/', label: '상담 목록', Icon: MessagesSquare, isActive: pathname === '/' || pathname.startsWith('/consultations/') },
    { to: '/stats', label: '통계', Icon: ChartColumn, isActive: pathname === '/stats' },
  ]

  return (
    <div className="min-h-dvh md:flex">
      <header className="border-line bg-canvas flex flex-col gap-3 border-b px-4 py-3 md:sticky md:top-0 md:h-dvh md:w-60 md:shrink-0 md:gap-6 md:border-r md:border-b-0 md:py-6">
        <Link to="/" className="font-brand text-accent flex items-center gap-2.5 text-xl font-semibold tracking-tight whitespace-nowrap md:px-2">
          <span className="bg-brand text-surface grid size-8 place-items-center rounded-lg">
            <MessageSquareText className="size-4.5" />
          </span>
          Consult History
        </Link>
        <nav aria-label="메뉴" className="flex gap-1 md:flex-col">
          {menus.map(({ to, label, Icon, isActive }) => (
            <Link
              key={to}
              to={to}
              aria-current={isActive ? 'page' : undefined}
              className="text-ink-muted hover:text-ink aria-[current]:bg-accent-soft aria-[current]:text-accent flex h-10 items-center gap-3 rounded-full px-4 font-semibold whitespace-nowrap transition"
            >
              <Icon className="size-4.5" />
              {label}
            </Link>
          ))}
        </nav>
      </header>
      <main className="min-w-0 flex-1 px-4 py-6 md:px-14 md:py-8">
        <div className="max-w-7xl">
          <Outlet />
        </div>
      </main>
      <ScrollRestoration />
    </div>
  )
}
