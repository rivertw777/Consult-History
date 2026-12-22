import type { RouteObject } from 'react-router'
import { ConsultationCreatePage } from '@/pages/ConsultationCreatePage'
import { ConsultationDetailPage } from '@/pages/ConsultationDetailPage'
import { ConsultationListPage } from '@/pages/ConsultationListPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { Layout } from './Layout'
import { RouteError } from './RouteError'

export const routes: RouteObject[] = [
  {
    element: <Layout />,
    errorElement: <RouteError />,
    children: [
      { path: '/', element: <ConsultationListPage /> },
      { path: '/consultations/new', element: <ConsultationCreatePage /> },
      { path: '/consultations/:id', element: <ConsultationDetailPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
