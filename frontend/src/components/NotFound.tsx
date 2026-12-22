import { Link } from 'react-router'
import { buttonStyles } from './buttonStyles'

export function NotFound({ message }: { message: string }) {
  return (
    <div className="py-20 text-center">
      <title>찾을 수 없음 | Consult History</title>
      <h1 className="mb-6 text-2xl font-extrabold tracking-tight">{message}</h1>
      <Link to="/" className={buttonStyles()}>
        목록으로
      </Link>
    </div>
  )
}
