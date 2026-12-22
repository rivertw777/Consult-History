const BASE =
  'inline-flex h-9 items-center justify-center rounded px-4 font-medium whitespace-nowrap disabled:cursor-not-allowed disabled:opacity-50'

const VARIANTS = {
  primary: 'bg-accent text-surface enabled:hover:bg-accent-hover [a]:hover:bg-accent-hover',
  secondary: 'border border-control bg-surface text-ink enabled:hover:bg-canvas [a]:hover:bg-canvas',
}

export type ButtonVariant = keyof typeof VARIANTS

export function buttonStyles(variant: ButtonVariant = 'secondary') {
  return `${BASE} ${VARIANTS[variant]}`
}
