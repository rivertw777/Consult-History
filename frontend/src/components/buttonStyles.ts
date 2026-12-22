const BASE =
  'inline-flex h-10 items-center justify-center gap-2 rounded-full px-5 font-semibold whitespace-nowrap transition disabled:cursor-not-allowed disabled:opacity-50'

const VARIANTS = {
  primary:
    'bg-brand text-surface shadow-md shadow-accent/25 enabled:hover:shadow-lg enabled:hover:shadow-accent/35 enabled:hover:brightness-110 [a]:hover:shadow-lg [a]:hover:shadow-accent/35 [a]:hover:brightness-110',
  secondary:
    'border border-line bg-surface text-ink enabled:hover:border-accent enabled:hover:text-accent [a]:hover:border-accent [a]:hover:text-accent',
  soft: 'bg-accent-soft text-accent enabled:hover:bg-accent enabled:hover:text-surface',
}

export type ButtonVariant = keyof typeof VARIANTS

export function buttonStyles(variant: ButtonVariant = 'secondary') {
  return `${BASE} ${VARIANTS[variant]}`
}
