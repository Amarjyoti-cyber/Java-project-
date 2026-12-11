
import { useEffect, useState } from 'react'
import './App.css'

const ITEM_CATEGORIES = [
  'Accessories',
  'Bags & Backpacks',
  'Books & Stationery',
  'Clothing',
  'Electronics',
  'ID Cards & Documents',
  'Jewelry & Watches',
  'Keys',
  'Sports Equipment',
  'Umbrellas',
  'Water Bottles',
  'Other'
]

const PAGE_TITLES = {
  home: 'Dashboard',
  lost: 'Lost Items',
  found: 'Found Items',
  browse: 'All Items',
  saved: 'Saved Items',
  detail: 'Item Details',
  claims: 'Manage Claims',
  users: 'Manage Users',
  analytics: 'Reports & Analytics',
  'activity-logs': 'Activity Logs',
  settings: 'Settings',
  about: 'About UniFind',
  'how-it-works': 'How It Works',
  help: 'Help & FAQs'
}

const SIDEBAR_ICONS = {
  dashboard: <><rect x="3" y="3" width="8" height="9" rx="1" /><rect x="14" y="3" width="7" height="5" rx="1" /><rect x="14" y="12" width="7" height="9" rx="1" /><rect x="3" y="16" width="8" height="5" rx="1" /></>,
  lost: <><circle cx="10.8" cy="10.8" r="7.3" /><path d="m16.2 16.2 4.3 4.3" /></>,
  found: <><path d="m12 3 8.5 4.5L12 12 3.5 7.5 12 3Z" /><path d="M3.5 7.5v9L12 21l8.5-4.5v-4" /><path d="M12 12v9" /><path d="m16 15 1.8 1.8 3.2-3.4" /></>,
  report: <><circle cx="12" cy="12" r="9" /><path d="M12 8v8M8 12h8" /></>,
  claims: <><rect x="5" y="4" width="14" height="17" rx="2" /><path d="M9 4V3h6v1M9 10h6M9 14h6M9 18h4" /></>,
  users: <><path d="M16 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" /><circle cx="10" cy="7" r="4" /><path d="M20 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" /></>,
  analytics: <><path d="M3 3v18h18" /><rect x="7" y="12" width="3" height="6" rx="1" /><rect x="14" y="8" width="3" height="10" rx="1" /></>,
  activity: <><path d="M3 12a9 9 0 1 0 3-6.7L3 8" /><path d="M3 3v5h5M12 7v5l4 2" /></>,
  settings: <><path d="M12 2.8v2M12 19.2v2M21.2 12h-2M4.8 12h-2M18.5 5.5l-1.4 1.4M6.9 17.1l-1.4 1.4M18.5 18.5l-1.4-1.4M6.9 6.9 5.5 5.5" /><circle cx="12" cy="12" r="4" /></>,
  all: <><path d="m12 2 9 5-9 5-9-5 9-5Z" /><path d="m3 12 9 5 9-5M3 17l9 5 9-5" /></>,
  saved: <><path d="M6 4h12v17l-6-4-6 4V4Z" /></>,
  guide: <><path d="M12 7v14M3 18V5.8A1.8 1.8 0 0 1 4.8 4H12v17H4.8A1.8 1.8 0 0 0 3 22M21 18V5.8A1.8 1.8 0 0 0 19.2 4H12" /></>,
  help: <><circle cx="12" cy="12" r="9" /><path d="M9.8 9a2.3 2.3 0 1 1 3.8 1.7c-1 .9-1.6 1.2-1.6 2.8M12 17h.01" /></>,
  about: <><circle cx="12" cy="12" r="9" /><path d="M12 11v5M12 8h.01" /></>
}

function SidebarIcon({ name }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
      {SIDEBAR_ICONS[name]}
    </svg>
  )
}

function App() {
  const pathname = window.location.pathname.replace(/\/+$/, '') || '/'
  const detailMatch = pathname.match(/^\/items\/(\d+)$/)
  const detailId = detailMatch ? Number(detailMatch[1]) : null
  const currentPage = detailId ? 'detail' : ({
    '/': 'home',
    '/lost': 'lost',
    '/found': 'found',
    '/browse': 'browse',
    '/saved': 'saved',
    '/claims': 'claims',
    '/users': 'users',
    '/analytics': 'analytics',
    '/activity-logs': 'activity-logs',
    '/settings': 'settings',
    '/about': 'about',
    '/how-it-works': 'how-it-works',
    '/help': 'help'
  }[pathname] || 'home')
  const pageTitle = PAGE_TITLES[currentPage] || 'UniFind'

  const [items, setItems] = useState([])
  const [loadError, setLoadError] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [favorites, setFavorites] = useState(() => {
    try {
      const saved = localStorage.getItem('campusfind-favorites')
      const parsed = saved ? JSON.parse(saved) : []
      return Array.isArray(parsed) ? parsed.filter(Number.isInteger) : []
    } catch (error) {
      console.error('Unable to load saved favorites.', error)
      return []
    }
  })
  const [favoritesError, setFavoritesError] = useState('')

  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState(
    currentPage === 'lost' ? 'LOST' : currentPage === 'found' ? 'FOUND' : 'ALL'
  )
  const [categoryFilter, setCategoryFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState(currentPage === 'saved' ? 'ALL' : 'ACTIVE')
  const [sortOrder, setSortOrder] = useState('newest')
  const [showForm, setShowForm] = useState(false)
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(false)

  const [form, setForm] = useState({
    name: '',
    category: '',
    location: '',
    type: 'LOST',
    description: ''
  })
  const [customCategory, setCustomCategory] = useState('')

  useEffect(() => {
    async function loadItems() {
      try {
        const response = await fetch('http://localhost:8080/api/items')
        if (!response.ok) {
          throw new Error('Unable to load items')
        }

        setItems(await response.json())
        setLoadError('')
      } catch {
        setLoadError('Unable to connect to the server.')
      } finally {
        setIsLoading(false)
      }
    }

    loadItems()
  }, [])

  const categories = [...new Set([
    ...ITEM_CATEGORIES,
    ...items.map((item) => item.category).filter(Boolean)
  ])]

  const filteredItems = items.filter((item) => {
    const matchesSearch =
      item.name.toLowerCase().includes(search.toLowerCase()) ||
      item.location.toLowerCase().includes(search.toLowerCase()) ||
      item.category.toLowerCase().includes(search.toLowerCase()) ||
      item.description.toLowerCase().includes(search.toLowerCase())

    const matchesFilter =
      filter === 'ALL' || item.type === filter

    const matchesCategory =
      categoryFilter === 'ALL' || item.category === categoryFilter

    const isResolved = item.status?.toUpperCase() === 'RESOLVED'
    const matchesStatus =
      statusFilter === 'ALL' ||
      (statusFilter === 'ACTIVE' && !isResolved) ||
      (statusFilter === 'RESOLVED' && isResolved)

    return matchesSearch && matchesFilter && matchesCategory && matchesStatus
  }).sort((a, b) => {
    if (sortOrder === 'name') {
      return a.name.localeCompare(b.name)
    }
    if (sortOrder === 'category') {
      return a.category.localeCompare(b.category)
    }
    if (sortOrder === 'location') {
      return a.location.localeCompare(b.location)
    }

    const dateDifference = new Date(b.date) - new Date(a.date)
    return sortOrder === 'oldest' ? -dateDifference : dateDifference
  })
  const visibleItems = currentPage === 'saved'
    ? filteredItems.filter((item) => favorites.includes(Number(item.id)))
    : filteredItems
  const savedItemCount = items.filter((item) => favorites.includes(Number(item.id))).length
  const lostItemCount = items.filter((item) => item.type?.toUpperCase() === 'LOST').length
  const foundItemCount = items.filter((item) => item.type?.toUpperCase() === 'FOUND').length
  const recentItems = [...items]
    .sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime())
    .slice(0, 6)
  const dashboardItems = recentItems.filter((item) =>
    [item.name, item.category, item.location, item.description]
      .some((value) => value.toLowerCase().includes(search.toLowerCase()))
  )
  const currentItem = items.find((item) => Number(item.id) === detailId)

  function toggleFavorite(itemId) {
    const numericId = Number(itemId)
    const nextFavorites = favorites.includes(numericId)
      ? favorites.filter((id) => id !== numericId)
      : [...favorites, numericId]

    setFavorites(nextFavorites)

    try {
      localStorage.setItem('campusfind-favorites', JSON.stringify(nextFavorites))
      setFavoritesError('')
    } catch (error) {
      console.error('Unable to save favorites.', error)
      setFavoritesError('Favorites could not be saved in this browser.')
    }
  }

  function exportItems() {
    const headers = ['ID', 'Name', 'Category', 'Location', 'Type', 'Status', 'Date', 'Description']
    const rows = visibleItems.map((item) => [
      item.id,
      item.name,
      item.category,
      item.location,
      item.type,
      item.status,
      item.date,
      item.description
    ])
    const csv = [headers, ...rows]
      .map((row) => row.map((value) => `"${String(value ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\r\n')
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'campusfind-reports.csv'
    link.click()
    URL.revokeObjectURL(url)
  }

  async function handleResolve(item) {
    const nextStatus = item.status?.toUpperCase() === 'RESOLVED' ? item.type : 'RESOLVED'

    try {
      const response = await fetch(`http://localhost:8080/api/items/${item.id}/status`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ status: nextStatus })
      })

      if (!response.ok) {
        throw new Error('Unable to update item status')
      }

      setItems((current) => current.map((currentItem) =>
        currentItem.id === item.id ? { ...currentItem, status: nextStatus } : currentItem
      ))
    } catch {
      alert('Unable to update item status. Please check the server.')
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()
    const report = {
      ...form,
      category: form.category === 'Other' ? customCategory.trim() : form.category
    }

    try {
      const response = await fetch('http://localhost:8080/api/items', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(report)
      })

      if (!response.ok) {
        throw new Error('Unable to report item')
      }

      const created = await response.json()
      setItems((current) => [
        {
          ...report,
          id: created.id,
          date: new Date().toISOString().split('T')[0],
          status: form.type
        },
        ...current
      ])

      setForm({
        name: '',
        category: '',
        location: '',
        type: 'LOST',
        description: ''
      })
      setCustomCategory('')

      setShowForm(false)
      alert('Item reported successfully!')
    } catch {
      alert('Unable to report item. Please check the server.')
    }
  }

  return (
    <div className={`app-shell ${isSidebarCollapsed ? 'is-sidebar-collapsed' : ''}`}>
      <aside className="sidebar">
        <a className="sidebar-brand" href="/" aria-label="UniFind dashboard">
          <span className="brand-icon" aria-hidden="true">UF</span>
          <span>
            <strong>UniFind</strong>
            <small>Campus Lost &amp; Found Portal</small>
          </span>
        </a>

        <nav className="sidebar-navigation" aria-label="Main navigation">
          <p className="sidebar-section-label">WORKSPACE</p>
          <a className={`sidebar-link ${currentPage === 'home' ? 'is-active' : ''}`} href="/" title="Dashboard">
            <span className="sidebar-icon"><SidebarIcon name="dashboard" /></span>Dashboard
          </a>
          <a className={`sidebar-link ${currentPage === 'lost' ? 'is-active' : ''}`} href="/lost" title="Lost Items">
            <span className="sidebar-icon"><SidebarIcon name="lost" /></span>Lost Items
          </a>
          <a className={`sidebar-link ${currentPage === 'found' ? 'is-active' : ''}`} href="/found" title="Found Items">
            <span className="sidebar-icon"><SidebarIcon name="found" /></span>Found Items
          </a>
          <button className={`sidebar-link ${showForm ? 'is-active' : ''}`} type="button" title="Report Item" onClick={() => setShowForm(true)}>
            <span className="sidebar-icon"><SidebarIcon name="report" /></span>Report Item
          </button>
          <a className={`sidebar-link ${currentPage === 'claims' ? 'is-active' : ''}`} href="/claims" title="Manage Claims">
            <span className="sidebar-icon"><SidebarIcon name="claims" /></span>Manage Claims
          </a>

          <p className="sidebar-section-label">ADMINISTRATION</p>
          <a className={`sidebar-link ${currentPage === 'users' ? 'is-active' : ''}`} href="/users" title="Manage Users">
            <span className="sidebar-icon"><SidebarIcon name="users" /></span>Manage Users
          </a>
          <a className={`sidebar-link ${currentPage === 'analytics' ? 'is-active' : ''}`} href="/analytics" title="Reports & Analytics">
            <span className="sidebar-icon"><SidebarIcon name="analytics" /></span>Reports &amp; Analytics
          </a>
          <a className={`sidebar-link ${currentPage === 'activity-logs' ? 'is-active' : ''}`} href="/activity-logs" title="Activity Logs">
            <span className="sidebar-icon"><SidebarIcon name="activity" /></span>Activity Logs
          </a>
          <a className={`sidebar-link ${currentPage === 'settings' ? 'is-active' : ''}`} href="/settings" title="Settings">
            <span className="sidebar-icon"><SidebarIcon name="settings" /></span>Settings
          </a>

          <p className="sidebar-section-label">LIBRARY &amp; SUPPORT</p>
          <a className={`sidebar-link ${currentPage === 'browse' ? 'is-active' : ''}`} href="/browse" title="All Items">
            <span className="sidebar-icon"><SidebarIcon name="all" /></span>All Items
          </a>
          <a className={`sidebar-link ${currentPage === 'saved' ? 'is-active' : ''}`} href="/saved" title="Saved Items">
            <span className="sidebar-icon"><SidebarIcon name="saved" /></span>Saved Items
            <span className="sidebar-count">{favorites.length}</span>
          </a>
          <a className={`sidebar-link ${currentPage === 'how-it-works' ? 'is-active' : ''}`} href="/how-it-works" title="How It Works">
            <span className="sidebar-icon"><SidebarIcon name="guide" /></span>How It Works
          </a>
          <a className={`sidebar-link ${currentPage === 'help' ? 'is-active' : ''}`} href="/help" title="Help & FAQs">
            <span className="sidebar-icon"><SidebarIcon name="help" /></span>Help &amp; FAQs
          </a>
          <a className={`sidebar-link ${currentPage === 'about' ? 'is-active' : ''}`} href="/about" title="About">
            <span className="sidebar-icon"><SidebarIcon name="about" /></span>About
          </a>
        </nav>

        <div className="sidebar-footer">
          <span className="sidebar-footer-mark" aria-hidden="true">UF</span>
          <span><strong>UniFind</strong><small>Campus Lost &amp; Found Portal</small></span>
        </div>
      </aside>

      <div className="app-main">
        <header className="app-header">
          <div className="header-leading">
            <button
              className="sidebar-toggle"
              type="button"
              aria-label={isSidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              aria-expanded={!isSidebarCollapsed}
              onClick={() => setIsSidebarCollapsed((collapsed) => !collapsed)}
            >
              <span aria-hidden="true">☰</span>
            </button>
            <div className="header-page-title">
              <span className="header-breadcrumb">UNIFIND <span>/</span> {pageTitle.toUpperCase()}</span>
              <h1>{pageTitle}</h1>
            </div>
          </div>
          <div className="header-tools">
            <label className="header-search">
              <span aria-hidden="true">⌕</span>
              <input
                type="search"
                aria-label="Search items"
                placeholder="Search items..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
              <span className="search-shortcut" aria-hidden="true">⌕</span>
            </label>
            <span className="notification-button" role="img" aria-label="Notifications">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
                <path d="M10 21h4" />
              </svg>
            </span>
            <div className="profile-section">
              <span className="profile-avatar" aria-hidden="true">CA</span>
              <span className="profile-copy"><strong>Campus Admin</strong><small>Administrator</small></span>
            </div>
          </div>
        </header>

        <div className="workspace">
      {currentPage === 'home' && <main className="dashboard-page">
        <div className="dashboard-welcome">
          <div>
            <span className="eyebrow">OVERVIEW</span>
            <h2>Campus inventory snapshot</h2>
            <p>Monitor item reports and keep the campus community connected.</p>
          </div>
          <button className="dashboard-report-button" type="button" onClick={() => setShowForm(true)}>
            <span aria-hidden="true">＋</span> Report Item
          </button>
        </div>

        <div className="dashboard-stats">
          <article className="metric-card">
            <span className="metric-icon total-icon" aria-hidden="true">▧</span>
            <div><p>Total Items</p><strong>{isLoading || loadError ? '—' : items.length}</strong><small>Reports in the campus system</small></div>
          </article>
          <article className="metric-card">
            <span className="metric-icon lost-icon" aria-hidden="true">↘</span>
            <div><p>Lost Items</p><strong>{isLoading || loadError ? '—' : lostItemCount}</strong><small>Reported as lost</small></div>
          </article>
          <article className="metric-card">
            <span className="metric-icon found-icon" aria-hidden="true">↗</span>
            <div><p>Found Items</p><strong>{isLoading || loadError ? '—' : foundItemCount}</strong><small>Reported as found</small></div>
          </article>
          <article className="metric-card unavailable-metric">
            <span className="metric-icon claims-icon" aria-hidden="true">▤</span>
            <div><p>Pending Claims</p><strong>—</strong><small>Claims API not available</small></div>
          </article>
        </div>

        <div className="dashboard-panels">
          <section className="dashboard-panel recent-items-panel">
            <div className="panel-heading">
              <div><h2>Recent Items</h2><p>Latest reports from the campus community</p></div>
              <a href="/browse" className="panel-link">View all items <span aria-hidden="true">→</span></a>
            </div>
            <div className="table-scroll">
              <table className="items-table">
                <thead>
                  <tr><th>ITEM</th><th>TYPE</th><th>LOCATION</th><th>DATE REPORTED</th><th>STATUS</th></tr>
                </thead>
                <tbody>
                  {loadError ? (
                    <tr><td className="table-empty" colSpan="5">{loadError}</td></tr>
                  ) : isLoading ? (
                    <tr><td className="table-empty" colSpan="5">Loading item reports...</td></tr>
                  ) : dashboardItems.length > 0 ? dashboardItems.map((item) => (
                    <tr key={item.id}>
                      <td><a className="table-item-link" href={`/items/${item.id}`}>{item.name}</a><small>{item.category}</small></td>
                      <td><span className={`table-type ${item.type?.toLowerCase()}`}>{item.type}</span></td>
                      <td>{item.location}</td>
                      <td>{item.date}</td>
                      <td><span className={`table-status ${item.status?.toUpperCase() === 'RESOLVED' ? 'is-resolved' : 'is-active'}`}>{item.status?.toUpperCase() === 'RESOLVED' ? 'Resolved' : 'Active'}</span></td>
                    </tr>
                  )) : (
                    <tr><td className="table-empty" colSpan="5">{recentItems.length > 0 ? 'No recent reports match this search.' : 'No item reports yet. Use Report Item to add the first one.'}</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

          <section className="dashboard-panel activity-panel">
            <div className="panel-heading">
              <div><h2>Recent Activity</h2><p>Latest item reports recorded</p></div>
            </div>
            {loadError ? <p className="activity-empty">{loadError}</p> : isLoading ? (
              <p className="activity-empty">Loading activity...</p>
            ) : dashboardItems.length > 0 ? (
              <ol className="activity-list">
                {dashboardItems.slice(0, 5).map((item) => (
                  <li key={item.id}>
                    <span className={`activity-marker ${item.type?.toLowerCase()}`} aria-hidden="true"></span>
                    <div><strong>{item.type?.toUpperCase() === 'FOUND' ? 'Found item reported' : 'Lost item reported'}</strong><p><a href={`/items/${item.id}`}>{item.name}</a> · {item.location}</p></div>
                    <time>{item.date}</time>
                  </li>
                ))}
              </ol>
            ) : (
              <p className="activity-empty">{recentItems.length > 0 ? 'No recent reports match this search.' : 'New item reports will appear here.'}</p>
            )}
          </section>
        </div>
      </main>}

      {(currentPage === 'browse' || currentPage === 'saved' || currentPage === 'lost' || currentPage === 'found') && <main className="page-content">
      <section
        className={`items-section ${currentPage === 'saved' ? 'saved-items-section' : 'browse-items-section'}`}
        id="items"
      >
        <div className="section-heading">
          <div>
            <span className="eyebrow">{currentPage === 'saved' ? 'YOUR COLLECTION' : currentPage === 'lost' ? 'LOST PROPERTY' : currentPage === 'found' ? 'FOUND PROPERTY' : 'CAMPUS COMMUNITY'}</span>
            <h2>{currentPage === 'saved' ? 'Your Saved Items' : currentPage === 'lost' ? 'Lost Items' : currentPage === 'found' ? 'Found Items' : 'All Reported Items'}</h2>
            <p>{currentPage === 'saved' ? 'Your favorite campus reports, saved on this device.' : 'Search, filter, and review campus item reports.'}</p>
          </div>
          {currentPage === 'saved' && (
            <div className="saved-count-badge" aria-label={`${savedItemCount} saved reports`}>
              <span aria-hidden="true">♥</span>
              <strong>{savedItemCount}</strong>
              <small>saved</small>
            </div>
          )}
        </div>

        <div className="search-area">
          <input
            type="text"
            placeholder="Search name, location, category, or description..."
            aria-label="Search reported items"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />

          <select
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
          >
            <option value="ALL">All Items</option>
            <option value="LOST">Lost Items</option>
            <option value="FOUND">Found Items</option>
          </select>

          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            aria-label="Filter by category"
          >
            <option value="ALL">All Categories</option>
            {categories.map((category) => (
              <option value={category} key={category}>{category}</option>
            ))}
          </select>

          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            aria-label="Filter by resolution status"
          >
            <option value="ACTIVE">Active Reports</option>
            <option value="RESOLVED">Resolved Reports</option>
            <option value="ALL">All Statuses</option>
          </select>

          <select
            value={sortOrder}
            onChange={(e) => setSortOrder(e.target.value)}
            aria-label="Sort reports"
          >
            <option value="newest">Newest First</option>
            <option value="oldest">Oldest First</option>
            <option value="name">Name A–Z</option>
            <option value="category">Category A–Z</option>
            <option value="location">Location A–Z</option>
          </select>

          <button
            type="button"
            className="utility-button"
            onClick={exportItems}
            disabled={visibleItems.length === 0}
          >
            Export CSV
          </button>
        </div>

        {favoritesError && <p className="inline-error" role="status">{favoritesError}</p>}
        {!isLoading && !loadError && (
          <p className="results-summary" role="status">
            Showing {visibleItems.length} {visibleItems.length === 1 ? 'report' : 'reports'}
          </p>
        )}

        <div className="item-grid">
          {loadError ? (
            <p className="empty-message">{loadError}</p>
          ) : isLoading ? (
            <p className="empty-message" role="status">Loading reports…</p>
          ) : visibleItems.length > 0 ? (
            visibleItems.map((item) => (
              <div className="item-card" key={item.id}>
                <div className="item-card-top">
                  <span className={`status ${item.status?.toUpperCase() === 'RESOLVED' ? 'resolved' : item.type.toLowerCase()}`}>
                    {item.status?.toUpperCase() === 'RESOLVED' ? 'RESOLVED' : item.type}
                  </span>
                  <span className="item-date">{item.date}</span>
                  <button
                    type="button"
                    className={`favorite-button ${favorites.includes(Number(item.id)) ? 'is-favorite' : ''}`}
                    onClick={() => toggleFavorite(item.id)}
                    aria-label={favorites.includes(Number(item.id)) ? `Remove ${item.name} from saved items` : `Save ${item.name}`}
                    aria-pressed={favorites.includes(Number(item.id))}
                  >
                    {favorites.includes(Number(item.id)) ? '♥' : '♡'}
                  </button>
                </div>

                <div className="item-icon">📦</div>

                <h3><a href={`/items/${item.id}`}>{item.name}</a></h3>
                <p>{item.description}</p>

                <div className="item-details">
                  <span>📁 {item.category}</span>
                  <span>📍 {item.location}</span>
                </div>

                <a className="detail-link" href={`/items/${item.id}`}>View report details →</a>

                <button
                  type="button"
                  className="resolve-button"
                  onClick={() => handleResolve(item)}
                >
                  {item.status?.toUpperCase() === 'RESOLVED' ? 'Reopen Report' : 'Mark Resolved'}
                </button>
              </div>
            ))
          ) : (
            <div className="empty-state">
              <span className="empty-state-icon">{currentPage === 'saved' ? '♡' : '⌕'}</span>
              <h3>{currentPage === 'saved' ? 'No saved reports yet' : 'No matching reports'}</h3>
              <p>{currentPage === 'saved' ? 'Save reports with the heart button and they’ll be collected here.' : 'Try changing your search or filters to see more results.'}</p>
              {currentPage === 'saved' && <a className="primary-button" href="/browse">Browse Items</a>}
              {currentPage === 'browse' && <button className="text-action" type="button" onClick={() => {
                setSearch('')
                setFilter('ALL')
                setCategoryFilter('ALL')
                setStatusFilter('ALL')
              }}>Clear filters</button>}
            </div>
          )}
        </div>
      </section>
      </main>}

      {(currentPage === 'claims' || currentPage === 'users' || currentPage === 'analytics' || currentPage === 'activity-logs' || currentPage === 'settings') && (
        <main className="unavailable-page">
          <div className="unavailable-card">
            <span className="unavailable-icon" aria-hidden="true">⌁</span>
            <span className="eyebrow">MODULE NOT CONNECTED</span>
            <h2>{pageTitle}</h2>
            <p>
              {currentPage === 'claims'
                ? 'Claims management is not available in the current backend. No claim data is being displayed.'
                : currentPage === 'users'
                  ? 'User administration is not available through the current backend API.'
                  : currentPage === 'analytics'
                    ? 'A dedicated analytics report is not available through the current backend API. Item totals remain available on the dashboard.'
                    : currentPage === 'activity-logs'
                      ? 'The current backend does not expose an activity log, so no event history is displayed.'
                      : 'Application settings are not currently stored or managed by the backend.'}
            </p>
            <div className="api-capability-note">
              <strong>Connected backend</strong>
              <span>Item reports: list, create, and update status.</span>
            </div>
            <a className="panel-link" href="/browse">Open item reports <span aria-hidden="true">→</span></a>
          </div>
        </main>
      )}

      {currentPage === 'detail' && <main className="detail-page">
        <a className="back-link" href="/browse">← Back to Browse Items</a>
        {isLoading ? (
          <p className="empty-message" role="status">Loading report…</p>
        ) : loadError ? (
          <p className="inline-error" role="alert">{loadError}</p>
        ) : currentItem ? (
          <article className="detail-card">
            <div className="item-card-top">
              <span className={`status ${currentItem.status?.toUpperCase() === 'RESOLVED' ? 'resolved' : currentItem.type.toLowerCase()}`}>
                {currentItem.status?.toUpperCase() === 'RESOLVED' ? 'RESOLVED' : currentItem.type}
              </span>
              <span className="item-date">{currentItem.date}</span>
            </div>
            <div className="detail-title-row">
              <div>
                <span className="eyebrow">ITEM REPORT</span>
                <h1>{currentItem.name}</h1>
              </div>
              <button
                type="button"
                className={`favorite-button ${favorites.includes(Number(currentItem.id)) ? 'is-favorite' : ''}`}
                onClick={() => toggleFavorite(currentItem.id)}
                aria-label={favorites.includes(Number(currentItem.id)) ? 'Remove from saved items' : 'Save item'}
                aria-pressed={favorites.includes(Number(currentItem.id))}
              >
                {favorites.includes(Number(currentItem.id)) ? '♥ Saved' : '♡ Save'}
              </button>
            </div>
            <p className="detail-description">{currentItem.description}</p>
            <div className="detail-facts">
              <p><strong>Category</strong><span>{currentItem.category}</span></p>
              <p><strong>Location</strong><span>{currentItem.location}</span></p>
              <p><strong>Report type</strong><span>{currentItem.type}</span></p>
              <p><strong>Status</strong><span>{currentItem.status || currentItem.type}</span></p>
            </div>
            <button type="button" className="resolve-button" onClick={() => handleResolve(currentItem)}>
              {currentItem.status?.toUpperCase() === 'RESOLVED' ? 'Reopen Report' : 'Mark Resolved'}
            </button>
          </article>
        ) : (
          <div className="empty-state">
            <h2>Report not found</h2>
            <p>This item may have been removed or the link may be incorrect.</p>
            <a className="primary-button" href="/browse">Browse Items</a>
          </div>
        )}
      </main>}

      {currentPage === 'about' && <main className="about-page">
        <span className="eyebrow">ABOUT CAMPUSFIND</span>
        <h1>Making campus life easier.</h1>
        <p className="about-lead">
          UniFind helps students report missing belongings, discover found
          items, and reconnect with their campus community.
        </p>
        <div className="about-cards">
          <article>
            <span>01</span>
            <h2>Report</h2>
            <p>Share what you lost or found with the campus community.</p>
          </article>
          <article>
            <span>02</span>
            <h2>Search</h2>
            <p>Browse reports and filter by item type, category, or status.</p>
          </article>
          <article>
            <span>03</span>
            <h2>Reconnect</h2>
            <p>Mark reports resolved when belongings make it back to their owners.</p>
          </article>
        </div>
        <a href="/browse" className="primary-button">Browse Items →</a>
      </main>}

      {currentPage === 'how-it-works' && <main className="info-page">
        <span className="eyebrow">A SIMPLE THREE-STEP PROCESS</span>
        <h1>How UniFind works</h1>
        <p className="info-lead">
          Report an item, search campus listings, and update a report when it
          has been reunited with its owner.
        </p>
        <div className="how-steps">
          <article>
            <span>01</span>
            <h2>Share a report</h2>
            <p>Choose lost or found, then add the item's name, category, location, and a helpful description.</p>
            <button type="button" className="text-action" onClick={() => setShowForm(true)}>Report an item →</button>
          </article>
          <article>
            <span>02</span>
            <h2>Search the listings</h2>
            <p>Look through reports by name, location, category, item type, or resolution status.</p>
            <a className="text-action" href="/browse">Browse items →</a>
          </article>
          <article>
            <span>03</span>
            <h2>Update the outcome</h2>
            <p>When an item is returned, mark its report resolved. You can reopen it if needed.</p>
          </article>
        </div>
      </main>}

      {currentPage === 'help' && <main className="info-page faq-page">
        <span className="eyebrow">HELP CENTER</span>
        <h1>Frequently asked questions</h1>
        <p className="info-lead">Quick answers to help you use the campus lost and found.</p>
        <div className="faq-list">
          <details>
            <summary>How do I report a lost or found item?</summary>
            <p>Select “Report Item” and fill in the name, category, location, type, and description. Required fields must be completed before submitting.</p>
          </details>
          <details>
            <summary>How can I find a specific report?</summary>
            <p>Open Browse Items and search by item name, location, category, or description. Use the filters to narrow the results.</p>
          </details>
          <details>
            <summary>What does “Mark Resolved” do?</summary>
            <p>It updates the report to show that the lost-and-found case has been resolved. Use “Reopen Report” if it needs attention again.</p>
          </details>
          <details>
            <summary>Can I edit or remove a report?</summary>
            <p>Editing and deleting reports are not currently available in the website.</p>
          </details>
        </div>
        <a href="/browse" className="primary-button">Browse Items →</a>
      </main>}

        </div>

        <footer className="app-footer">
        <div className="brand">
          <span className="brand-icon" aria-hidden="true">UF</span>
          <span>UniFind</span>
        </div>
          <p>Campus Lost &amp; Found Portal · © 2026</p>
        </footer>
      </div>

      {showForm && (
        <div className="modal-overlay">
          <form className="report-form" onSubmit={handleSubmit}>
            <button
              type="button"
              className="close-button"
              onClick={() => setShowForm(false)}
            >
              ×
            </button>

            <h2>Report an Item</h2>
            <p>Enter the details of your lost or found item.</p>

            <label>Item Name</label>
            <input
              required
              value={form.name}
              onChange={(e) => setForm({...form, name: e.target.value})}
              placeholder="Enter item name"
            />

            <label htmlFor="item-category">Category</label>
            <select
              id="item-category"
              required
              value={form.category}
              onChange={(e) => {
                setForm({...form, category: e.target.value})
                if (e.target.value !== 'Other') {
                  setCustomCategory('')
                }
              }}
            >
              <option value="" disabled>Select a category</option>
              {ITEM_CATEGORIES.map((category) => (
                <option value={category} key={category}>{category}</option>
              ))}
            </select>

            {form.category === 'Other' && (
              <>
                <label htmlFor="custom-category">Custom Category</label>
                <input
                  id="custom-category"
                  required
                  value={customCategory}
                  onChange={(e) => setCustomCategory(e.target.value)}
                  placeholder="Enter a category"
                />
              </>
            )}

            <label>Location</label>
            <input
              required
              value={form.location}
              onChange={(e) => setForm({...form, location: e.target.value})}
              placeholder="Where was it lost or found?"
            />

            <label>Item Type</label>
            <select
              value={form.type}
              onChange={(e) => setForm({...form, type: e.target.value})}
            >
              <option value="LOST">Lost</option>
              <option value="FOUND">Found</option>
            </select>

            <label>Description</label>
            <textarea
              required
              value={form.description}
              onChange={(e) => setForm({...form, description: e.target.value})}
              placeholder="Describe the item"
            />

            <button type="submit" className="submit-button">
              Submit Report
            </button>
          </form>
        </div>
      )}

    </div>
  )
}
export default App