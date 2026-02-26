import { useEffect } from 'react';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { accessRequestsAPI } from '../api/pages';


import { Link, useLocation } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';
import { useSearchStore } from '../store/searchStore';
import { pagesAPI } from '../api/pages';
import { connectWebSocket, disconnectWebSocket } from '../websocket/websocket';


const navItems = [
//   { path: '/spaces', label: 'For you', icon: 'person' },
//   { path: '/spaces', label: 'Templates', icon: 'document' },
  { path: '/spaces', label: 'Recent', icon: 'clock' },
  { path: '/spaces', label: 'Starred', icon: 'star' },
  { path: '/spaces', label: 'Spaces', icon: 'grid' },
//   { path: '/spaces', label: 'Apps', icon: 'apps' },
];

const iconMap = {
  person: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
    </svg>
  ),
  document: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
    </svg>
  ),
  clock: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  star: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z" />
    </svg>
  ),
  grid: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
    </svg>
  ),
  apps: (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 10h16M4 14h16M4 18h16" />
    </svg>
  ),
};

export default function ConfluenceLayout({ children, headerRight = null, showPageHeader = false, pageTitle = '', pageUpdatedAt = '', pageAuthor = '', createHref = '/spaces', prependCreateLink = false }) {
  const location = useLocation();
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [processingId, setProcessingId] = useState(null);
  const [myRequests, setMyRequests] = useState([]);



  const navigate = useNavigate();

  const recentPages = JSON.parse(localStorage.getItem('confluence_recent_pages') || '[]');
  const searchQuery = useSearchStore((s) => s.searchQuery);
  const setSearchQuery = useSearchStore((s) => s.setSearchQuery);
  const setSearchResults = useSearchStore((s) => s.setSearchResults);

   const handleLogout = () => {
                logout();
                setShowUserMenu(false);
                navigate('/login');
              };

const loadNotifications = async () => {
  try {
    const [incomingRes, myRes] = await Promise.all([
      accessRequestsAPI.getMyPending(),
      accessRequestsAPI.getMyRequests()
    ]);

    setNotifications(incomingRes.data || []);
    setMyRequests(myRes.data || []);

  } catch (err) {
    console.error("Failed to load notifications");
  }
};

      const handleApprove = async (requestId, role) => {
        try {
          setProcessingId(requestId);
          await accessRequestsAPI.approve(requestId, role);
          await loadNotifications(); // refresh list
        } catch (err) {
          console.error("Approve failed");
        } finally {
          setProcessingId(null);
        }
      };

      const handleReject = async (requestId) => {
        try {
          setProcessingId(requestId);
          await accessRequestsAPI.reject(requestId);
          await loadNotifications(); // refresh list
        } catch (err) {
          console.error("Reject failed");
        } finally {
          setProcessingId(null);
        }
      };

      useEffect(() => {
        if (!user) return;
        loadNotifications();
      }, [user]);
  const pendingIncoming = notifications.length;

  const approvedMine = myRequests.filter(
    r => r.status === "APPROVED"
  ).length;

  const totalNotifications = pendingIncoming + approvedMine;


useEffect(() => {
  if (!user) return;

  const client = connectWebSocket(
    null,
    (msg) => {
      if (msg.type === "NOTIFICATION") {
        loadNotifications(); // refresh instantly
      }
    }
  );

  return () => disconnectWebSocket();
}, [user]);





  useEffect(() => {

    if (!searchQuery.trim()) {
      setSearchResults(null);

      return;

    }



    const t = setTimeout(() => {
      pagesAPI.search(searchQuery.trim())
        .then((r) => setSearchResults(r.data || []))
        .catch(() => setSearchResults([]));
    }, 200);
    return () => clearTimeout(t);
  }, [searchQuery, setSearchResults]);

  return (
    <div className="flex min-h-screen bg-white">
      {/* Left Sidebar */}
      <aside className="w-64 flex-shrink-0 border-r border-gray-200 bg-white flex flex-col">
        <div className="p-4 border-b border-gray-100">
          <Link to="/spaces" className="flex items-center gap-2">
            <div className="w-8 h-8 rounded bg-blue-600 flex items-center justify-center text-white font-bold text-lg">C</div>
            <span className="font-semibold text-gray-900">Confluence</span>
          </Link>
        </div>
        <nav className="p-2 flex-1">
          {navItems.map((item) => (
            <Link
              key={item.label}
              to={item.path}
              className={`flex items-center gap-3 px-3 py-2 rounded-md text-sm font-medium ${
                location.pathname === item.path ? 'bg-blue-50 text-blue-700' : 'text-gray-700 hover:bg-gray-100'
              }`}
            >
              <span className="text-gray-500">{iconMap[item.icon]}</span>
              {item.label}
            </Link>
          ))}
        </nav>
        <div className="p-3 border-t border-gray-100">
          <p className="px-3 text-sm font-bold text-gray-900 mb-2">
            {user?.username || 'Personal'}
          </p>
          {recentPages.slice(0, 8).map((p) => (
            <Link
              key={p.id}
              to={`/pages/${p.id}`}
              className="block px-3 py-1.5 text-sm text-gray-700 hover:bg-gray-100 rounded truncate"
            >
              {p.title || 'Untitled'}
            </Link>
          ))}
        </div>
      </aside>

      {/* Main content */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Header - matches Confluence-style layout */}
        <header className="h-14 flex-shrink-0 border-b border-gray-200 bg-white flex items-center px-6 gap-6">
          {/* Left: Logo + Confluence text */}
          <Link to="/spaces" className="flex items-center gap-2 flex-shrink-0">
            <div className="w-8 h-8 rounded bg-blue-600 flex items-center justify-center text-white font-bold text-lg">C</div>
            <span className="font-semibold text-gray-900">Confluence</span>
          </Link>

          {/* Center: Prominent centered Search */}
          <div className="flex-1 flex justify-center max-w-2xl mx-auto">
            <input
              type="search"
              placeholder="Search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full px-4 py-2.5 bg-gray-50 border border-gray-200 rounded-lg text-sm text-gray-900 placeholder-gray-500 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent focus:bg-white"
            />
          </div>

          {/* Right: + Create, custom buttons, avatar */}
          <div className="flex items-center gap-2 flex-shrink-0">
            {prependCreateLink && (
              <Link
                to={createHref}
                className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
              >
                + Create
              </Link>
            )}
            {headerRight}
            {!headerRight && !prependCreateLink && (
              <Link
                to={createHref}
                className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
              >
                + Create
              </Link>
            )}

<div className="relative">
  <button
    onClick={() => setShowNotifications((prev) => !prev)}
    className="relative w-8 h-8 flex items-center justify-center rounded-md hover:bg-gray-100"
  >
    🔔


{totalNotifications > 0 && (
  <span className="absolute -top-1 -right-1 bg-red-600 text-white text-xs px-1 rounded-full">
    {totalNotifications}
  </span>
)}

  </button>

  {showNotifications && (
    <div className="absolute right-0 mt-2 w-80 bg-white border border-gray-200 rounded-lg shadow-lg z-50 p-3">
      <h4 className="font-semibold mb-2 text-sm">Notifications</h4>


{notifications.length === 0 && myRequests.length === 0 && (
  <p className="text-xs text-gray-500">No notifications</p>
)}

  {notifications.length > 0 && (
    <>
      <h5 className="text-xs font-semibold text-gray-500 mb-1 mt-2">
        Incoming Requests
      </h5>

      {notifications.map((n) => (
        <div key={n.id} className="text-sm border-b py-2">
          <p>
            {n.requestedByName} requested <b>{n.requestedRole}</b>
          </p>
          <p className="text-xs text-gray-500 mb-2">{n.pageTitle}</p>

          {n.status === "PENDING" && (
            <div className="flex gap-2">
              <button
                disabled={processingId === n.id}
                onClick={() => handleApprove(n.id, n.requestedRole)}
                className="px-2 py-1 text-xs bg-green-100 text-green-700 rounded"
              >
                Approve
              </button>

              <button
                disabled={processingId === n.id}
                onClick={() => handleReject(n.id)}
                className="px-2 py-1 text-xs bg-red-100 text-red-700 rounded"
              >
                Reject
              </button>
            </div>
          )}
        </div>
      ))}
    </>
  )}
{myRequests.length > 0 && (
  <>
    <h5 className="text-xs font-semibold text-gray-500 mb-1 mt-3">
      My Requests
    </h5>

    {myRequests.map((r) => (
      <div key={r.id} className="text-sm border-b py-2">
        <p>
          {r.pageTitle}
        </p>

        <p className={`text-xs ${
          r.status === "APPROVED"
            ? "text-green-600"
            : r.status === "REJECTED"
            ? "text-red-600"
            : "text-yellow-600"
        }`}>
          {r.status}
        </p>
      </div>
    ))}
  </>
)}





    </div>
  )}
</div>

<div className="relative">

  {/* Avatar button */}
  <button
    onClick={() => setShowUserMenu((prev) => !prev)}
    className="w-8 h-8 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-sm font-semibold"
  >
    {(user?.username || 'U').charAt(0).toUpperCase()}
  </button>

  {/* Dropdown */}
  {showUserMenu && (
    <div className="absolute right-0 mt-2 w-36 bg-white border border-gray-200 rounded-md shadow-lg z-50">
      <button
        onClick={handleLogout}
        className="w-full text-left px-4 py-2 text-sm text-red-600 hover:bg-gray-50"
      >
        Logout
      </button>
    </div>
  )}
</div>

          </div>
        </header>

        {/* Page sub-header (for editor: "Page" + "Edited just now") */}
        {showPageHeader && (
          <div className="px-6 py-2 border-b border-gray-100 flex items-center gap-4 text-sm text-gray-500">
            <span className="flex items-center gap-1.5">
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
              </svg>
              Page
            </span>
            <span>{pageUpdatedAt || 'Edited just now'}</span>
          </div>
        )}

        {/* Content area */}
        <main className="flex-1 overflow-auto">
          {children}
        </main>
      </div>
    </div>
  );
}

export function addToRecentPages(page) {
  if (!page?.id) return;
  let list = JSON.parse(localStorage.getItem('confluence_recent_pages') || '[]');
  list = list.filter((p) => p.id !== page.id);
  list.unshift({ id: page.id, title: page.title, spaceId: page.spaceId });
  localStorage.setItem('confluence_recent_pages', JSON.stringify(list.slice(0, 20)));
}
