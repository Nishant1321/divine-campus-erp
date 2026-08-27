import { useEffect, useState } from 'react'
import api from '../api/client'
import PageMotion from '../components/PageMotion'

const emptyForm = { tenantCode: '', tenantName: '', email: '' }

export default function TenantsPage() {
  const [tenants, setTenants] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')

  const load = async () => {
    const { data } = await api.get('/api/tenants')
    setTenants(data)
  }

  useEffect(() => {
    load().catch((err) => setError(err.response?.data?.message || 'Failed to load tenants'))
  }, [])

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await api.post('/api/tenants', form)
      setForm(emptyForm)
      await load()
    } catch (err) {
      setError(err.response?.data?.message || 'Create failed')
    }
  }

  const toggleStatus = async (tenant) => {
    const status = tenant.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    await api.patch(`/api/tenants/${tenant.tenantCode}/status`, { status })
    await load()
  }

  return (
    <PageMotion as="section" className="panel">
      <div className="panel-head">
        <div>
          <p className="eyebrow">Platform administration</p>
          <h2>Tenants</h2>
        </div>
      </div>

      <form className="form-grid" onSubmit={onSubmit}>
        <input placeholder="Tenant code" value={form.tenantCode} onChange={(e) => setForm({ ...form, tenantCode: e.target.value })} required />
        <input placeholder="Tenant name" value={form.tenantName} onChange={(e) => setForm({ ...form, tenantName: e.target.value })} required />
        <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
        <button type="submit">Create tenant</button>
      </form>

      {error && <p className="error">{error}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Name</th>
              <th>Email</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {tenants.map((t) => (
              <tr key={t.id}>
                <td>{t.tenantCode}</td>
                <td>{t.tenantName}</td>
                <td>{t.email}</td>
                <td>{t.status}</td>
                <td>
                  <button type="button" className="linkish" onClick={() => toggleStatus(t)}>
                    {t.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PageMotion>
  )
}
