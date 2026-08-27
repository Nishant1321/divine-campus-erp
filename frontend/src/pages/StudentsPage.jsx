import { useCallback, useEffect, useState } from 'react'
import api from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useTenantRealtime } from '../hooks/useTenantRealtime'
import PageMotion from '../components/PageMotion'

const emptyForm = { studentCode: '', name: '', email: '', mobile: '', courseId: '' }

export default function StudentsPage() {
  const { canWrite } = useAuth()
  const [students, setStudents] = useState([])
  const [courses, setCourses] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [live, setLive] = useState(false)

  const load = useCallback(async () => {
    const [s, c] = await Promise.all([api.get('/api/students'), api.get('/api/courses')])
    setStudents(s.data)
    setCourses(c.data)
  }, [])

  useEffect(() => {
    load().catch((err) => setError(err.response?.data?.message || 'Failed to load students'))
  }, [load])

  // Live updates via WebSocket/STOMP — no polling
  useTenantRealtime({
    onStudentEvent: () => {
      setLive(true)
      load().catch(() => {})
    },
    onCourseEvent: () => {
      setLive(true)
      load().catch(() => {})
    }
  })

  const courseName = (id) => courses.find((c) => c.id === id)?.courseName || id || '—'

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    const payload = {
      ...form,
      courseId: form.courseId ? Number(form.courseId) : null
    }
    try {
      if (editingId) {
        await api.put(`/api/students/${editingId}`, payload)
      } else {
        await api.post('/api/students', payload)
      }
      setForm(emptyForm)
      setEditingId(null)
      // List will also refresh from WebSocket push
      await load()
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data?.validationErrors?.[0]?.message || 'Save failed')
    }
  }

  const onEdit = (student) => {
    setEditingId(student.id)
    setForm({
      studentCode: student.studentCode,
      name: student.name,
      email: student.email,
      mobile: student.mobile || '',
      courseId: student.courseId || ''
    })
  }

  const onDelete = async (id) => {
    if (!window.confirm('Delete this student?')) return
    await api.delete(`/api/students/${id}`)
    await load()
  }

  return (
    <PageMotion as="section" className="panel">
      <div className="panel-head">
        <div>
          <p className={`eyebrow ${live ? 'live-badge' : ''}`}>
            Student management {live ? '· live' : ''}
          </p>
          <h2>Students</h2>
        </div>
      </div>

      {canWrite && (
        <form className="form-grid" onSubmit={onSubmit}>
          <input placeholder="Student code" value={form.studentCode} onChange={(e) => setForm({ ...form, studentCode: e.target.value })} required />
          <input placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          <input placeholder="Mobile" value={form.mobile} onChange={(e) => setForm({ ...form, mobile: e.target.value })} />
          <select value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })}>
            <option value="">Select course</option>
            {courses.map((c) => (
              <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
            ))}
          </select>
          <button type="submit">{editingId ? 'Update student' : 'Add student'}</button>
        </form>
      )}

      {error && <p className="error">{error}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Student Code</th>
              <th>Name</th>
              <th>Email</th>
              <th>Course</th>
              {canWrite && <th>Actions</th>}
            </tr>
          </thead>
          <tbody>
            {students.length === 0 ? (
              <tr>
                <td colSpan={canWrite ? 5 : 4} className="empty-state">
                  No students in this tenant yet.
                </td>
              </tr>
            ) : (
              students.map((s) => (
                <tr key={s.id}>
                  <td>{s.studentCode}</td>
                  <td>{s.name}</td>
                  <td>{s.email}</td>
                  <td>{courseName(s.courseId)}</td>
                  {canWrite && (
                    <td className="actions">
                      <button type="button" className="linkish" onClick={() => onEdit(s)}>Edit</button>
                      <button type="button" className="linkish danger" onClick={() => onDelete(s.id)}>Delete</button>
                    </td>
                  )}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </PageMotion>
  )
}
