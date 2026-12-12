import { useCallback, useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import { api, printOrDownloadPdf } from '../api'

const STATUSES = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'DELIVERED', 'CANCELLED', 'PAID']
const PAYMENT_STATUSES = ['PENDING', 'PAID']

const emptyForm = { customerId: '', tableNumber: '', items: [{ menuItemId: '', quantity: 1, specialInstructions: '' }] }

export default function Orders({ currentUser }) {
  const isManager = currentUser?.role === 'MANAGER'
  const isCashier = currentUser?.role === 'CASHIER'
  const isWaiter = currentUser?.role === 'WAITER'
  const [orders, setOrders] = useState([])
  const [customers, setCustomers] = useState([])
  const [menuItems, setMenuItems] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [paymentFilter, setPaymentFilter] = useState('')
  const [loading, setLoading] = useState(false)
  const [printing, setPrinting] = useState({})
  const [generatingReceipts, setGeneratingReceipts] = useState({})
  const [editingOrder, setEditingOrder] = useState(null)

  const userId = currentUser?.id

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
      setForm(emptyForm); setEditingOrder(null); load()
    } catch (e) { toast.error(e.message) } finally { setLoading(false) }
  }

  const updateStatus = async (id, status, userId) => {
    try {
      await api(`/api/orders/${id}/status?status=${status}`, { method: 'PUT', headers: { 'X-User-Id': userId } })
      toast.success('Status updated'); load()
    } catch (e) { toast.error(e.message) }
  }

  const cancelOrder = async (id, userId) => {
    if (!confirm('Cancel this order?')) return
    try {
      await api(`/api/orders/${id}/cancel`, { method: 'PUT', headers: { 'X-User-Id': userId } })
      toast.success('Order cancelled'); load()
    } catch (e) { toast.error(e.message) }
  }

  const modifyOrder = async (id) => {
    try {
      const body = {
        customerId: parseInt(form.customerId),
        tableNumber: parseInt(form.tableNumber),
        items: form.items.map(it => ({ menuItemId: parseInt(it.menuItemId), quantity: parseInt(it.quantity), specialInstructions: it.specialInstructions || null })),
      }
      await api(`/api/orders/${id}`, { method: 'PUT', body: JSON.stringify(body), headers: { 'X-User-Id': userId } })
      toast.success('Order modified')
      setForm(emptyForm); setEditingOrder(null); load()
    } catch (e) { toast.error(e.message) }
  }

  const markPaid = async (id) => {
    try {
      await api(`/api/orders/${id}/payment-status?paymentStatus=PAID`, { method: 'PATCH' })
      toast.success('Marked as paid'); load()
    } catch (e) { toast.error(e.message) }
  }

  const generateReceiptForOrder = async (orderId) => {
    setGeneratingReceipts(p => ({ ...p, [orderId]: true }))
    try {
      const receipt = await api(`/api/receipts/order/${orderId}`, { method: 'POST' })
      toast.success('Receipt generated')
      load()
      return receipt
    } catch (e) { toast.error(e.message || 'Failed to generate receipt') } finally {
      setGeneratingReceipts(p => { const rest = { ...p }; delete rest[orderId]; return rest })
    }
  }

  const fetchExistingReceipt = async (orderId) => {
    try { return await api(`/api/receipts/order/${orderId}`) } catch { return null }
  }

  const generateReceipt = async (orderId) => {
    return await api(`/api/receipts/order/${orderId}`, { method: 'POST' })
  }

  const printReceipt = async (orderId) => {
    setPrinting(p => ({ ...p, [orderId]: true }))
    try {
      let receipt = await fetchExistingReceipt(orderId)
      if (!receipt) {
        try {
          receipt = await generateReceipt(orderId)
        } catch {
          receipt = await fetchExistingReceipt(orderId)
          if (!receipt) throw new Error('Receipt could not be generated')
        }
      }
      await printOrDownloadPdf(`/api/receipts/${receipt.id}/download`, `receipt-${receipt.id}.pdf`)
      toast.success('Receipt ready to print')
    } catch (e) { toast.error(e.message || 'Failed to print receipt') } finally {
      setPrinting(p => { const rest = { ...p }; delete rest[orderId]; return rest })
    }
  }

  const canUpdateStatus = (o) => {
    if (isManager) return true
    if (isWaiter && o.waiterId === currentUser.id) return true
    return false
  }

  const vatRate = 0.18
  const calcVat = (total) => {
    const vatExclusive = total / (1 + vatRate)
    const vatIncluded = total - vatExclusive
    return { vatExclusive, vatIncluded }
  }

  const canModify = (o) => {
    if (isManager) return true
    if (isWaiter && o.waiterId === currentUser.id) return o.status !== 'CANCELLED' && o.status !== 'DELIVERED'
    return false
  }

  const canCancel = (o) => {
    if (isManager) return o.status !== 'CANCELLED'
    if (isWaiter && o.waiterId === currentUser.id) return o.status !== 'CANCELLED' && o.status !== 'DELIVERED' && o.status !== 'SERVED'
    return false
  }

  const canMarkPaid = (o) => {
    if (!(isManager || isCashier)) return false
    return o.paymentStatus !== 'PAID'
  }

  const startEdit = (o) => {
    if (!canModify(o)) return
    setEditingOrder(o.id)
    setForm({
      customerId: o.customerId?.toString() ?? '',
      tableNumber: o.tableNumber?.toString() ?? '',
      items: (o.items ?? []).map(it => ({
        menuItemId: it.menuItemId?.toString() ?? '',
        quantity: it.quantity ?? 1,
        specialInstructions: it.specialInstructions ?? ''
      }))
    })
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

      {editingOrder !== null && (
        <div className="rounded-2xl border border-emerald-200 bg-white p-5 space-y-3">
          <h3 className="text-lg font-bold text-emerald-950">Modify Order #{editingOrder}</h3>
          <form onSubmit={(e) => { e.preventDefault(); modifyOrder(editingOrder, userId) }} className="grid gap-3 sm:grid-cols-4 space-y-3">
            <select value={form.customerId} onChange={e => setForm(p => ({ ...p, customerId: e.target.value }))} className="input" required>
              <option value="">Select Customer *</option>
              {customers.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <input placeholder="Table Number *" type="number" min="1" value={form.tableNumber} onChange={e => setForm(p => ({ ...p, tableNumber: e.target.value }))} className="input" required />
            <div className="sm:col-span-4">
              <p className="text-sm font-semibold text-emerald-950 mb-1">Order Items</p>
              {form.items.map((item, i) => (
                <div key={i} className="grid gap-2 sm:grid-cols-4 items-end">
                  <select value={item.menuItemId} onChange={e => updateItem(i, 'menuItemId', e.target.value)} className="input" required>
                    <option value="">Select Menu Item *</option>
                    {menuItems.map(m => <option key={m.id} value={m.id}>{m.name} — {m.price}</option>)}
                  </select>
                  <input placeholder="Qty" type="number" min="1" value={item.quantity} onChange={e => updateItem(i, 'quantity', e.target.value)} className="input" required />
                  <input placeholder="Special instructions" value={item.specialInstructions} onChange={e => updateItem(i, 'specialInstructions', e.target.value)} className="input" />
                  {form.items.length > 1 && <button type="button" onClick={() => removeItem(i)} className="btn-xs-danger">✕</button>}
                </div>
              ))}
              <div className="flex gap-2">
                <button type="button" onClick={addItem} className="btn-secondary text-sm">+ Add Item</button>
              </div>
            </div>
            <div className="flex gap-2 sm:col-span-4">
              <button type="submit" disabled={loading} className="btn-primary">Save Changes</button>
              <button type="button" onClick={() => { setForm(emptyForm); setEditingOrder(null) }} className="btn-secondary">Cancel Edit</button>
            </div>
          </form>
        </div>
      )}

      {!editingOrder && (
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
            <div key={i} className="grid gap-2 sm:grid-cols-4 items-end">
              <select value={item.menuItemId} onChange={e => updateItem(i, 'menuItemId', e.target.value)} className="input" required>
                <option value="">Select Menu Item *</option>
                {menuItems.map(m => <option key={m.id} value={m.id}>{m.name} — {m.price}</option>)}
              </select>
              <input placeholder="Qty" type="number" min="1" value={item.quantity} onChange={e => updateItem(i, 'quantity', e.target.value)} className="input" required />
              <input placeholder="Special instructions" value={item.specialInstructions} onChange={e => updateItem(i, 'specialInstructions', e.target.value)} className="input" />
              {form.items.length > 1 && <button type="button" onClick={() => removeItem(i)} className="btn-xs-danger">✕</button>}
            </div>
          ))}
          <div className="flex gap-2">
            <button type="button" onClick={addItem} className="btn-secondary text-sm">+ Add Item</button>
            <button type="submit" disabled={loading} className="btn-primary">Place Order</button>
          </div>
        </form>
      )}

      <div className="overflow-x-auto rounded-2xl border border-emerald-200 bg-white">
        <table className="w-full text-sm">
          <thead className="bg-emerald-50 text-emerald-900">
            <tr>
              {['Order #', 'Customer', 'Waiter', 'Table', 'Subtotal', 'VAT (18%)', 'Total', 'Status', 'Payment', 'Date', 'Items', 'Receipt', 'Actions'].map(h => (
                <th key={h} className="px-4 py-3 text-left font-semibold">{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {filtered.map(o => (
              <tr key={o.id} className="border-t border-emerald-100 group">
                <td className="px-4 py-3 font-medium">{o.orderNumber}</td>
                <td className="px-4 py-3">{o.customerName}</td>
                <td className="px-4 py-3">{o.waiterName}</td>
                <td className="px-4 py-3">{o.tableNumber}</td>
                <td className="px-4 py-3">{calcVat(o.totalAmount).vatExclusive.toFixed(0)}</td>
                <td className="px-4 py-3">{calcVat(o.totalAmount).vatIncluded.toFixed(0)}</td>
                <td className="px-4 py-3 font-medium">{o.totalAmount}</td>
                <td className="px-4 py-3">
                  {canUpdateStatus(o) ? (
                    <select defaultValue={o.status} onChange={e => updateStatus(o.id, e.target.value, userId)} className="input py-1 text-xs">
                      {STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
                    </select>
                  ) : (
                    <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-800">{o.status}</span>
                  )}
                </td>
                <td className="px-4 py-3">
                  <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${o.paymentStatus === 'PAID' ? 'bg-green-100 text-green-800' : 'bg-emerald-100 text-emerald-800'}`}>
                    {o.paymentStatus}
                  </span>
                </td>
                <td className="px-4 py-3">{new Date(o.orderDate).toLocaleDateString()}</td>
                <td className="px-4 py-3">
                  <ul className="text-xs text-emerald-600/70 leading-tight">
                    {(o.items ?? []).slice(0, 3).map(it => (
                      <li key={it.id}>{it.menuItemName} x{it.quantity}</li>
                    ))}
                    {(o.items ?? []).length > 3 && <li className="text-emerald-500">+{(o.items.length - 3)} more</li>}
                  </ul>
                </td>
                <td className="px-4 py-3">
                  {o.receiptNumber ? (
                    <span className="text-xs font-medium text-emerald-800 truncate" title={o.receiptNumber}>
                      {o.receiptNumber}
                    </span>
                  ) : (
                    <span className="text-xs text-emerald-400">—</span>
                  )}
                </td>
                <td className="px-4 py-3">
                  <div className="flex gap-2 flex-wrap">
                    {o.receiptNumber && o.receiptId ? (
                      <>
                        <button
                          onClick={() => printReceipt(o.id)}
                          disabled={printing[o.id]}
                          className="btn-xs-secondary text-xs"
                        >
                          {printing[o.id] ? 'Printing…' : 'Print'}
                        </button>
                        <button
                          onClick={() => printOrDownloadPdf(`/api/receipts/${o.receiptId}/download`, `receipt-${o.receiptId}.pdf`)}
                          className="btn-xs-secondary text-xs"
                        >
                          Download
                        </button>
                      </>
                    ) : (
                      <button
                        onClick={() => generateReceiptForOrder(o.id)}
                        disabled={generatingReceipts[o.id]}
                        className="btn-xs-secondary text-xs"
                      >
                        {generatingReceipts[o.id] ? 'Generating…' : 'Generate Receipt'}
                      </button>
                    )}
                    {canModify(o) && (
                      <button onClick={() => startEdit(o)} className="btn-xs-secondary text-xs">Modify</button>
                    )}
                    {canCancel(o) && (
                      <button onClick={() => cancelOrder(o.id, userId)} className="btn-xs-secondary text-xs">Cancel</button>
                    )}
                    {canMarkPaid(o) && (
                      <button onClick={() => markPaid(o.id)} className="btn-xs-secondary text-xs" disabled={o.paymentStatus === 'PAID'}>
                        Mark Paid
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
            {filtered.length === 0 && (
              <tr><td colSpan={11} className="px-4 py-6 text-center text-emerald-700/60">No orders found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}
