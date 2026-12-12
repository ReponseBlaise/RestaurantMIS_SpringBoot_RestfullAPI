import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import { api } from '../api'
import { FaCheckCircle, FaTimesCircle } from 'react-icons/fa'

const ROLES = ['MANAGER', 'WAITER', 'CASHIER']

const emptyUser = { username: '', password: '', fullName: '', role: 'WAITER', phone: '', email: '' }

export default function Users() {
  const [users, setUsers] = useState([])
  const [form, setForm] = useState(emptyUser)
  const [editId, setEditId] = useState(null)
  const [loading, setLoading] = useState(false)

  const loadUsers = async () => {
    try {
      const d = await api('/api/users')
      setUsers(d.content ?? d)
    } catch (e) { toast.error(e.message) }
  }

  useEffect(() => {
    ;(async () => { await loadUsers() })()
  }, [])

      const handleSubmit = async (e) => {
    e.preventDefault(); setLoading(true)
    try {
      const body = { ...form, phone: form.phone || null, email: form.email || null }
      if (editId) {
        await api(`/api/users/${editId}`, { method: 'PUT', body: JSON.stringify(body) })
        toast.success('User updated')
      } else {
        await api('/api/users', { method: 'POST', body: JSON.stringify(body) })
        toast.success('User created')
      }
      setForm(emptyUser); setEditId(null); loadUsers()
    } catch (e) { toast.error(e.message) } finally { setLoading(false) }
  }

  const handleToggleActive = async (id, currentlyActive) => {
    const action = currentlyActive ? 'deactivate' : 'activate'
    if (!confirm(`${action} this user?`)) return
    try {
      await api(`/api/users/${id}/toggle-active`, { method: 'PATCH' })
      toast.success(`User ${action}d`)
      loadUsers()
    } catch (e) { toast.error(e.message) }
  }

  const startEdit = (u) => {
    setEditId(u.id)
    setForm({ username: u.username, password: '', fullName: u.fullName, role: u.role, phone: u.phone ?? '', email: u.email ?? '' })
  }

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-bold text-emerald-950">User Management</h2>
      <p className="text-sm text-emerald-700/70">Only the Manager can create and manage users.</p>

      <form onSubmit={handleSubmit} className="rounded-2xl border border-emerald-200 bg-white p-5 space-y-3 sm:grid-cols-4">
        <input placeholder="Username *" value={form.username} onChange={e => setForm(p => ({ ...p, username: e.target.value }))} className="input" required />
        <input placeholder="Password *" type="password" value={form.password} onChange={e => setForm(p => ({ ...p, password: e.target.value }))} className="input" required />
        <input placeholder="Full Name *" value={form.fullName} onChange={e => setForm(p => ({ ...p, fullName: e.target.value }))} className="input" required />
        <select value={form.role} onChange={e => setForm(p => ({ ...p, role: e.target.value }))} className="input" required>
          {ROLES.map(r => <option key={r} value={r}>{r}</option>)}
        </select>
        <input placeholder="Phone" value={form.phone} onChange={e => setForm(p => ({ ...p, phone: e.target.value }))} className="input sm:col-span-2" />
        <input placeholder="Email" type="email" value={form.email} onChange={e => setForm(p => ({ ...p, email: e.target.value }))} className="input sm:col-span-2" />
        <div className="flex gap-2 sm:col-span-4">
          <button type="submit" disabled={loading} className="btn-primary">{editId ? 'Update User' : 'Create User'}</button>
          {editId && <button type="button" onClick={() => { setEditId(null); setForm(emptyUser) }} className="btn-secondary">Cancel</button>}
        </div>
      </form>

      <div className="overflow-x-auto rounded-2xl border border-emerald-200 bg-white">
        <table className="w-full text-sm">
          <thead className="bg-emerald-50 text-emerald-900">
            <tr>{['Username', 'Full Name', 'Role', 'Phone', 'Email', 'Active', 'Actions'].map(h => <th key={h} className="px-4 py-3 text-left font-semibold">{h}</th>)}</tr>
          </thead>
          <tbody>
            {users.map(u => (
              <tr key={u.id} className="border-t border-emerald-100">
                <td className="px-4 py-3">{u.username}</td>
                <td className="px-4 py-3">{u.fullName}</td>
                <td className="px-4 py-3"><span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${u.role === 'MANAGER' ? 'bg-emerald-100 text-emerald-800' : 'bg-blue-100 text-blue-800'}`}>{u.role}</span></td>
                <td className="px-4 py-3">{u.phone ?? '—'}</td>
                <td className="px-4 py-3">{u.email ?? '—'}</td>
                <td className="px-4 py-3">{u.isActive ? <FaCheckCircle size={14} className="text-green-600" /> : <FaTimesCircle size={14} className="text-red-600" />}</td>
                <td className="px-4 py-3">
                  <div className="flex gap-2">
                    <button onClick={() => startEdit(u)} className="btn-xs-secondary">Edit</button>
                    <button
                      onClick={() => handleToggleActive(u.id, u.isActive)}
                      className={`btn-xs-secondary ${u.isActive ? 'bg-red-100 text-red-800' : 'bg-green-100 text-green-800'}`}
                    >
                      {u.isActive ? 'Deactivate' : 'Activate'}
                    </button>
                  </div>
                </td>
              </tr>
            ))}
            {users.length === 0 && <tr><td colSpan={7} className="px-4 py-6 text-center text-emerald-700/60">No users yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  )
}
