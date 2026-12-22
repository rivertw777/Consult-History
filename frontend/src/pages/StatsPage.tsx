import { StatsSummary } from '@/features/consultations/components/StatsSummary'

export function StatsPage() {
  return (
    <>
      <title>통계 | Consult History</title>
      <h1 className="mb-5 flex h-10 items-center text-2xl font-extrabold tracking-tight">통계</h1>
      <StatsSummary />
    </>
  )
}
