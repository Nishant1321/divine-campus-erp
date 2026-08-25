import { useEffect, useState } from 'react'
import api from '../api/client'
import { useAuth } from '../context/AuthContext'

const emptyForm = { courseCode: '', courseName: '', duration: 12, status: 'ACTIVE' }

export default function CoursesPage() {
  const { canWrite } = useAuth()
  const [courses, setCourses] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')

  const load = async () => {
    const { data } = await api.get('/api/courses')
    setCourses(data)
  }

  useEffect(() => {
    load().catch((err) => setError(err.response?.data?.message || 'Failed to load courses'))
  }, [])

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    const payload = { ...form, duration: Number(form.duration) }
    try {
      if (editingId) {
        await api.put(`/api/courses/${editingId}`, payload)
      } else {
        await api.post('/api/courses', payload)
      }
      setForm(emptyForm)
      setEditingId(null)
      await load()
    } catch (err) {
      setError(err.response?.data?.message || 'Save failed')
    }
  }

  const onEdit = (course) => {
    setEditingId(course.id)
    setForm({
      courseCode: course.courseCode,
      courseName: course.courseName,
      duration: course.duration,
      status: course.status
    })
  }

  const onDelete = async (id) => {
    if (!window.confirm('Delete this course?')) return
    await api.delete(`/api/courses/${id}`)
    await load()
  }

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <p className="eyebrow">Course management</p>
          <h2>Courses</h2>
        </div>
      </div>

      {canWrite && (
        <form className="form-grid" onSubmit={onSubmit}>
          <input placeholder="Course code" value={form.courseCode} onChange={(e) => setForm({ ...form, courseCode: e.target.value })} required />
          <input placeholder="Course name" value={form.courseName} onChange={(e) => setForm({ ...form, courseName: e.target.value })} required />
          <input type="number" min="1" placeholder="Duration (months)" value={form.duration} onChange={(e) => setForm({ ...form, duration: e.target.value })} required />
          <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
            <option value="ACTIVE">ACTIVE</option>
            <option value="INACTIVE">INACTIVE</option>
          </select>
          <button type="submit">{editingId ? 'Update course' : 'Add course'}</button>
        </form>
      )}

      {error && <p className="error">{error}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Course Code</th>
              <th>Course Name</th>
              <th>Duration</th>
              <th>Status</th>
              {canWrite && <th>Action</th>}
            </tr>
          </thead>
          <tbody>
            {courses.map((c) => (
              <tr key={c.id}>
                <td>{c.courseCode}</td>
                <td>{c.courseName}</td>
                <td>{c.duration} months</td>
                <td>{c.status}</td>
                {canWrite && (
                  <td className="actions">
                    <button type="button" className="linkish" onClick={() => onEdit(c)}>Edit</button>
                    <button type="button" className="linkish danger" onClick={() => onDelete(c.id)}>Delete</button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}
