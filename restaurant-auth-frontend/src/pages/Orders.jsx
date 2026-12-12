import { useCallback, useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import { api } from '../api'

const STATUSES = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'DELIVERED', 'CANCELLED', 'PAID']
const PAYMENT_STATUSES = ['PENDING', 'PAID']

export default function Orders({ currentUser }) {
  const isManager = currentUser?.role === 'MANAGER'
  const isCashier = currentUser?.role === 'CASHIER'
  const [orders, setOrders] = useState([])
  const [customers, setCustomers] = useState([])
  const [menuItems, setMenuItems] = useState([])
  const [form, setForm] = useState({ customerId: '', tableNumber: '', items: [{ menuItemId: '', quantity: 1, specialInstructions: '' }] })
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [paymentFilter, setPaymentFilter] = useState('')
  const [loading, setLoading] = useState(false)
  const [printing, setPrinting] = useState({})

  const ordersUrl = (isManager || currentUser?.role === 'CASHIER')
    ? '/api/orders'
    : `/api/orders/waiter/${currentUser.id}`

  const load = useCallback(async () => {
    try {
      const [o, c, m] = await Promise.all([
        api(ordersUrl),
        api('/api/customers'),
        api('/api/menu-items'),
      ])
      setOrders(o.content ?? o)
      setCustomers(c.content ?? c)
      setMenuItems(m.content ?? m)
    } catch (e) { toast.error(e.message) }
  }, [ordersUrl])

  useEffect(() => {
    ;(async () => { await load() })()
  }, [load])

  const addItem = () => setForm(p => ({ ...p, items: [...p.items, { menuItemId: '', quantity: 1, specialInstructions: '' }] }))
  const removeItem = (i) => setForm(p => ({ ...p, items: p.items.filter((_, idx) => idx !== i) }))
  const updateItem = (i, field, val) => setForm(p => {
    const items = [...p.items]; items[i] = { ...items[i], [field]: val }; return { ...p, items }
  })

  const handleSubmit = async (e) => {
    e.preventDefault(); setLoading(true)
    try {
      const body = {
        customerId: parseInt(form.customerId),
        tableNumber: parseInt(form.tableNumber),
        items: form.items.map(it => ({ menuItemId: parseInt(it.menuItemId), quantity: parseInt(it.quantity), specialInstructions: it.specialInstructions || null })),
      }
      await api('/api/orders', { method: 'POST', body: JSON.stringify(body) })
      toast.success('Order created')
      setForm({ customerId: '', tableNumber: '', items: [{ menuItemId: '', quantity: 1, specialInstructions: '' }] })
      load()
    } catch (e) { toast.error(e.message) } finally { setLoading(false) }
  }

  const updateStatus = async (id, status) => {
    try {
      await api(`/api/orders/${id}/status?status=${status}`, { method: 'PUT' })
      toast.success('Status updated'); load()
    } catch (e) { toast.error(e.message) }
  }

  const markPaid = async (id) => {
    try {
      await api(`/api/orders/${id}/payment-status?paymentStatus=PAID`, { method: 'PATCH' })
      toast.success('Marked as paid'); load()
    } catch (e) { toast.error(e.message) }
  }

  const fetchExistingReceipt = async (orderId) => {
    try {
      return await api(`/api/receipts/order/${orderId}`)
    } catch { return null }
  }

  const generateReceipt = async (orderId) => {
    return await api(`/api/receipts/order/${orderId}`, { method: 'POST' })
  }

  const printReceipt = async (orderId) => {
    setPrinting(p => ({ ...p, [orderId]: true }))
    try {
      let receipt = await fetchExistingReceipt(orderId)
      if (!receipt) receipt = await generateReceipt(orderId)
      const token = sessionStorage.getItem('token')
      const viewUrl = `/api/receipts/${receipt.id}/view`
      const win = window.open(viewUrl, '_blank')
      if (!win) {
        const res = await fetch(viewUrl, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
        if (!res.ok) throw new Error('Failed to open receipt')
        const blob = await res.blob()
        const url = window.URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `receipt-${receipt.id}.pdf`
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        window.URL.revokeObjectURL(url)
      }
      toast.success('Receipt opened for printing')
    } catch (e) { toast.error(e.message || 'Failed to print receipt') } finally {
      setPrinting(p => { const rest = { ...p }; delete rest[orderId]; return rest })
    }
  }

  const filtered = orders.filter(o => {
    const q = search.toLowerCase()
    const matchSearch = !q ||
      String(o.orderNumber || '').toLowerCase().includes(q) ||
      String(o.customerName || '').toLowerCase().includes(q) ||
      String(o.waiterName || '').toLowerCase().includes(q) ||
      String(o.tableNumber).includes(q) ||
      String(o.totalAmount).includes(q) ||
      String(o.status || '').toLowerCase().includes(q) ||
      String(o.paymentStatus || '').toLowerCase().includes(q) ||
      String(o.paymentMethod || '').toLowerCase().includes(q)
    const matchStatus = !statusFilter || o.status === statusFilter
    const matchPayment = !paymentFilter || o.paymentStatus === paymentFilter
    return matchSearch && matchStatus && matchPayment
  })

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <h2 className="text-2xl font-bold text-emerald-950">Orders</h2>
        <div className="flex gap-2">
          <input
            type="text"
            placeholder="Search any field…"
            value={search}
            onChange={e => setSearch(e.target.value)}
            className="input w-full sm:w-64"
          />
          <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)} className="input">
            <option value="">All Status</option>
            {STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
          </select>
          <select value={paymentFilter} onChange={e => setPaymentFilter(e.target.value)} className="input">
            <option value="">All Payment</option>
            {PAYMENT_STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="rounded-2xl border border-emerald-200 bg-white p-5 space-y-3">
        <div className="grid gap-3 sm:grid-cols-2">
          <select value={form.customerId} onChange={e => setForm(p => ({ ...p, customerId: e.target.value }))} className="input" required>
            <option value="">Select Customer *</option>
            {customers.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input placeholder="Table Number *" type="number" min="1" value={form.tableNumber} onChange={e => setForm(p => ({ ...p, tableNumber: e.target.value }))} className="input" required />
        </div>

        <p className="text-sm font-semibold text-emerald-950">Order Items</p>
        {form.items.map((item, i) => (
          <div key={i} className="grid gap-2 sm:grid-cols-3 items-end">
            <select value={item.menuItemId} onChange={e => updateItem(i, 'menuItemId', e.target.value)} className="input" required>
              <option value="">Select Menu Item *</option>
              {menuItems.map(m => <option key={m.id} value={m.id}>{m.name} — {m.price}</option>)}
            </select>
            <input placeholder="Qty" type="number" min="1" value={item.quantity} onChange={e => updateItem(i, 'quantity', e.target.value)} className="input" required />
            <div className="flex gap-2">
              <input placeholder="Special instructions" value={item.specialInstructions} onChange={e => updateItem(i, 'specialInstructions', e.target.value)} className="input flex-1" />
              {form.items.length > 1 && <button type="button" onClick={() => removeItem(i)} className="btn-xs-danger">✕</button>}
            </div>
          </div>
        ))}
        <div className="flex gap-2">
          <button type="button" onClick={addItem} className="btn-secondary text-sm">+ Add Item</button>
          <button type="submit" disabled={loading} className="btn-primary">Place Order</button>
        </div>
      </form>

      <div className="overflow-x-auto rounded-2xl border border-emerald-200 bg-white">
        <table className="w-full text-sm">
          <thead className="bg-emerald-50 text-emerald-900">
            <tr>
              {['Order #', 'Customer', 'Waiter', 'Table', 'Total', 'Status', 'Payment', 'Date', 'Actions'].map(h => (
                <th key={h} className="px-4 py-3 text-left font-semibold">{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {filtered.map(o => (
              <tr key={o.id} className="border-t border-emerald-100">
                <td className="px-4 py-3 font-medium">{o.orderNumber}</td>
                <td className="px-4 py-3">{o.customerName}</td>
                <td className="px-4 py-3">{o.waiterName}</td>
                <td className="px-4 py-3">{o.tableNumber}</td>
                <td className="px-4 py-3">{o.totalAmount}</td>
                <td className="px-4 py-3">
                  <select defaultValue={o.status} onChange={e => updateStatus(o.id, e.target.value)} className="input py-1 text-xs">
                    {STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
                  </select>
                </td>
                <td className="px-4 py-3">
                  <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${o.paymentStatus === 'PAID' ? 'bg-green-100 text-green-800' : 'bg-emerald-100 text-emerald-800'}`}>
                    {o.paymentStatus}
                  </span>
                </td>
                <td className="px-4 py-3">{new Date(o.orderDate).toLocaleDateString()}</td>
                <td className="px-4 py-3">
                  <div className="flex gap-2 flex-wrap">
                    <button
                      onClick={() => printReceipt(o.id)}
                      disabled={printing[o.id]}
                      className="btn-xs-secondary text-xs"
                    >
                      {printing[o.id] ? 'Printing…' : 'Print Receipt'}
                    </button>
                    {(isManager || isCashier) && (
                      <button onClick={() => markPaid(o.id)} className="btn-xs-secondary text-xs" disabled={o.paymentStatus === 'PAID'}>
                        Mark Paid
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
            {filtered.length === 0 && (
              <tr><td colSpan={9} className="px-4 py-6 text-center text-emerald-700/60">No orders found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}
