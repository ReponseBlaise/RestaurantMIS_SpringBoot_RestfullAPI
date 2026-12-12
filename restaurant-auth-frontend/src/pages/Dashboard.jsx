import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import { api } from '../api'
import { FaUsers, FaUserFriends, FaUtensils, FaShoppingBag, FaClock, FaMoneyBill } from 'react-icons/fa'

export default function Dashboard({ onNavigate, currentUser }) {
  const isManager = currentUser?.role === 'MANAGER'
  const isCashier = currentUser?.role === 'CASHIER'
  const [stats, setStats] = useState({
    totalUsers: 0,
    totalCustomers: 0,
    totalMenuItems: 0,
    totalOrders: 0,
    pendingOrders: 0,
    totalRevenue: 0
  })

  const load = async () => {
    try {
      const data = await api('/api/dashboard')
      setStats(data)
    } catch (e) { toast.error(e.message) }
  }

  useEffect(() => {
    ;(async () => { await load() })()
  }, [])

  const showManagementStats = isManager

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h2 className="text-2xl font-bold text-emerald-950">Dashboard</h2>
        <button onClick={load} className="btn-secondary text-sm">Refresh</button>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {showManagementStats && (
          <>
            <StatCard title="Total Users" value={stats.totalUsers} Icon={FaUsers} color="bg-blue-100 text-blue-800" />
            <StatCard title="Total Customers" value={stats.totalCustomers} Icon={FaUserFriends} color="bg-emerald-100 text-emerald-800" />
            <StatCard title="Menu Items" value={stats.totalMenuItems} Icon={FaUtensils} color="bg-indigo-100 text-indigo-800" />
          </>
        )}
        <StatCard title="Total Orders" value={stats.totalOrders} Icon={FaShoppingBag} color="bg-purple-100 text-purple-800" />
        <StatCard title="Pending Orders" value={stats.pendingOrders} Icon={FaClock} color="bg-amber-100 text-amber-800" />
        <StatCard title="Total Revenue" value={formatMoney(stats.totalRevenue)} Icon={FaMoneyBill} color="bg-emerald-100 text-emerald-800" />
      </div>

      <div className="rounded-2xl border border-emerald-200 bg-white p-6">
        <h3 className="text-lg font-semibold text-emerald-950 mb-4">Quick Actions</h3>
        <div className="grid gap-3 sm:grid-cols-3">
          {isManager && <button onClick={() => onNavigate('Users')} className="btn-primary">Manage Users</button>}
          <button onClick={() => onNavigate('Menu')} className="btn-secondary">Manage Menu</button>
          <button onClick={() => onNavigate('Orders')} className="btn-secondary">View Orders</button>
          <button onClick={() => onNavigate('Customers')} className="btn-secondary">View Customers</button>
          {(isManager || isCashier) && <button onClick={() => onNavigate('Receipts')} className="btn-secondary">View Receipts</button>}
          {isManager && <button onClick={() => onNavigate('Locations')} className="btn-secondary">Manage Locations</button>}
        </div>
      </div>
    </div>
  )
}

function StatCard({ title, value, Icon: IconComponent, color }) {
  const [bg, text] = color.split(' ')
  return (
    <div className="rounded-xl border border-emerald-200 bg-white p-5 flex flex-col">
      <div className="flex items-end justify-between mb-3">
        <div>
          <p className="text-sm text-emerald-500">{title}</p>
          <p className={`text-2xl font-bold ${text}`}>{value}</p>
        </div>
        <div className={`rounded-lg p-2 ${bg}`}>
          <IconComponent size={20} />
        </div>
      </div>
    </div>
  )
}

function formatMoney(amount) {
  if (amount == null) return 'RWF 0'
  return new Intl.NumberFormat('rw-RW', {
    style: 'currency',
    currency: 'RWF',
    minimumFractionDigits: 0
  }).format(amount)
}
