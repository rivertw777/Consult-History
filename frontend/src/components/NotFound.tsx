import { Link } from 'react-router'
import { buttonStyles } from './buttonStyles'

export function NotFound({ message }: { message: string }) {
  return (
    <div className="py-20 text-center">
      <title>찾을 수 없음 | 상담 이력 관리</title>
      <h1 className="mb-6 text-xl font-bold">{message}</h1>
      <Link to="/" className={buttonStyles()}>
        목록으로
      </Link>
    </div>
  )
}
