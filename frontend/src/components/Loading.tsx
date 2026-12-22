export function Loading({ label = '불러오는 중' }: { label?: string }) {
  return (
    <output className="text-ink-muted flex items-center gap-2">
      <span
        aria-hidden
        className="border-line border-t-accent size-4 animate-spin rounded-full border-2 motion-reduce:animate-none"
      />
      {label}
    </output>
  )
}
