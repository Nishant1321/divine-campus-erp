import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import PageMotion from '../components/PageMotion'

export default function DashboardPage() {
  const { user, canWrite } = useAuth()

  return (
    <PageMotion as="section" className="panel">
      <p className="eyebrow">Overview</p>
      <h2>Welcome back, {user?.name}</h2>
      <p className="lede">
        You are working inside tenant <strong>{user?.tenantName || user?.tenantId}</strong> with role{' '}
        <strong>{user?.role}</strong>. All student and course queries are filtered by the JWT tenant
        claim on the backend.
      </p>
      <div className="action-row">
        <Link className="primary-link" to="/students">Manage students</Link>
        <Link className="primary-link" to="/courses">Manage courses</Link>
      </div>
      <div className="stat-grid stagger">
        <article>
          <h3>Tenant</h3>
          <p>{user?.tenantId}</p>
        </article>
        <article>
          <h3>Role</h3>
          <p>{user?.role}</p>
        </article>
        <article>
          <h3>Access</h3>
          <p>{canWrite ? 'Create / update / delete' : 'View only'}</p>
        </article>
      </div>
    </PageMotion>
  )
}
