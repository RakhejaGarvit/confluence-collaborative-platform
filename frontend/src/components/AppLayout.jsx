import { useEffect, useState, useRef } from 'react';
import { useNavigate, Link, useLocation } from 'react-router-dom';
import { accessRequestsAPI } from '../api/documents';
import { documentsAPI } from '../api/documents';
import { useAuthStore } from '../store/authStore';
import { useSearchStore } from '../store/searchStore';
import { connectWebSocket, disconnectWebSocket } from '../websocket/websocket';

const navItems = [
  { path: '/workspaces?filter=recent', filter: 'recent', label: 'Recent', icon: 'clock' },
  { path: '/workspaces?filter=starred', filter: 'starred', label: 'Starred', icon: 'star' },
  { path: '/workspaces?filter=workspaces', filter: 'workspaces', label: 'Workspaces', icon: 'grid' },
];

const iconMap = {
  clock: (<svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>),
  star: (<svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z" /></svg>),
  grid: (<svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" /></svg>),
};

export default function AppLayout({ children, headerRight = null, showPageHeader = false, pageTitle = '', pageUpdatedAt = '', pageAuthor = '', createHref = '/workspaces', prependCreateLink = false }) {
  const location = useLocation();
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [processingId, setProcessingId] = useState(null);
  const [myRequests, setMyRequests] = useState([]);
  const navigate = useNavigate();
  const recentDocs = JSON.parse(localStorage.getItem('collab_recent_docs') || '[]');
  const searchQuery = useSearchStore((s) => s.searchQuery);
  const searchResults = useSearchStore((s) => s.searchResults);
  const setSearchQuery = useSearchStore((s) => s.setSearchQuery);
  const setSearchResults = useSearchStore((s) => s.setSearchResults);
  const clearSearch = useSearchStore((s) => s.clearSearch);
  
  const [seenRequestIds, setSeenRequestIds] = useState(() => {
    try {
      const stored = localStorage.getItem('collab_seen_requests');
      const parsed = stored ? JSON.parse(stored) : [];
      return Array.isArray(parsed) ? parsed.map(String) : [];
    } catch (e) {
      return [];
    }
  });

  const [showSearchDropdown, setShowSearchDropdown] = useState(false);
  const searchContainerRef = useRef(null);

  useEffect(() => {
    const handleOutsideClick = (e) => {
      if (searchContainerRef.current && !searchContainerRef.current.contains(e.target)) {
        setShowSearchDropdown(false);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  useEffect(() => {
    clearSearch();
    setShowSearchDropdown(false);
  }, [location.pathname, clearSearch]);

  const handleLogout = () => { logout(); setShowUserMenu(false); navigate('/login'); };

  const loadNotifications = async () => {
    try {
      const [incomingRes, myRes] = await Promise.all([accessRequestsAPI.getMyPending(), accessRequestsAPI.getMyRequests()]);
      setNotifications(incomingRes.data?.data || incomingRes.data || []);
      setMyRequests(myRes.data?.data || myRes.data || []);
    } catch (err) { console.error('Failed to load notifications'); }
  };

  const handleApprove = async (requestId, role) => {
    try { setProcessingId(requestId); await accessRequestsAPI.approve(requestId, role); await loadNotifications(); }
    catch (err) { console.error('Approve failed'); } finally { setProcessingId(null); }
  };

  const handleReject = async (requestId) => {
    try { setProcessingId(requestId); await accessRequestsAPI.reject(requestId); await loadNotifications(); }
    catch (err) { console.error('Reject failed'); } finally { setProcessingId(null); }
  };

  useEffect(() => { if (!user) return; loadNotifications(); }, [user]);

  // Mark resolved requests as seen when the notifications dropdown is opened
  useEffect(() => {
    if (showNotifications && myRequests.length > 0) {
      const resolvedIds = myRequests
        .filter(r => r.status === 'APPROVED' || r.status === 'REJECTED')
        .map(r => String(r.id));
      if (resolvedIds.length > 0) {
        setSeenRequestIds((prev) => {
          const prevArr = Array.isArray(prev) ? prev : [];
          const newSeen = Array.from(new Set([...prevArr.map(String), ...resolvedIds]));
          localStorage.setItem('collab_seen_requests', JSON.stringify(newSeen));
          return newSeen;
        });
      }
    }
  }, [showNotifications, myRequests]);

  const pendingIncoming = notifications.length;
  const unreadApprovedMine = myRequests.filter(r => (r.status === 'APPROVED' || r.status === 'REJECTED') && !seenRequestIds.includes(String(r.id))).length;
  const totalNotifications = pendingIncoming + unreadApprovedMine;

  useEffect(() => {
    if (!user) return;
    const userId = user.id || user.userId;
    const notifTopic = `/topic/notifications/${userId}`;
    const handleNotif = (msg) => {
      if (msg) loadNotifications();
    };
    connectWebSocket(notifTopic, handleNotif);
    return () => disconnectWebSocket(notifTopic, handleNotif);
  }, [user]);

  useEffect(() => {
    if (!searchQuery.trim()) {
      setSearchResults(null);
      return;
    }
    setSearchResults(null);
    const t = setTimeout(() => {
      documentsAPI.search(searchQuery.trim())
        .then((r) => setSearchResults(r.data?.data || r.data || []))
        .catch(() => setSearchResults([]));
    }, 250);
    return () => clearTimeout(t);
  }, [searchQuery, setSearchResults]);

  return (
    <div className="flex min-h-screen bg-white">
      <aside className="w-64 flex-shrink-0 border-r border-gray-200 bg-white flex flex-col">
        <div className="p-4 border-b border-gray-100">
          <Link to="/workspaces" className="flex items-center gap-2">
            <div className="w-8 h-8 rounded bg-blue-600 flex items-center justify-center text-white font-bold text-lg">C</div>
            <span className="font-semibold text-gray-900">CollabSpace</span>
          </Link>
        </div>
        <nav className="p-2 flex-shrink-0 space-y-1">
          {navItems.map((item) => {
            const query = new URLSearchParams(location.search);
            const currentFilter = query.get('filter') || 'workspaces';
            const isActive = location.pathname === '/workspaces' && (
              item.filter === currentFilter ||
              (item.filter === 'workspaces' && !query.has('filter'))
            );
            return (
              <Link key={item.label} to={item.path}
                className={`flex items-center gap-3 px-3 py-2 rounded-md text-sm font-medium ${isActive ? 'bg-blue-50 text-blue-700' : 'text-gray-700 hover:bg-gray-100'}`}>
                <span className={isActive ? 'text-blue-600' : 'text-gray-500'}>{iconMap[item.icon]}</span>
                {item.label}
              </Link>
            );
          })}
        </nav>
        <div className="p-3 border-t border-gray-100 flex-1 overflow-y-auto min-h-0 flex flex-col">
          {searchQuery.trim() ? (
            <div className="flex-1 overflow-y-auto">
              <p className="px-3 text-xs font-bold text-gray-400 uppercase tracking-wider mb-2">Search Results</p>
              {searchResults === null ? (
                <p className="px-3 text-xs text-gray-500 italic py-1">Searching...</p>
              ) : searchResults.length === 0 ? (
                <p className="px-3 text-xs text-gray-500 italic py-1">No matches found</p>
              ) : (
                <div className="space-y-0.5">
                  {searchResults.slice(0, 10).map((d) => (
                    <Link key={d.id} to={`/documents/${d.id}`}
                      className="block px-3 py-1.5 text-sm text-gray-700 hover:bg-blue-50 hover:text-blue-700 rounded truncate font-medium">
                      📄 {d.title || 'Untitled'}
                    </Link>
                  ))}
                </div>
              )}
            </div>
          ) : (
            <div className="flex-1 overflow-y-auto">
              <p className="px-3 text-xs font-bold text-gray-400 uppercase tracking-wider mb-2">Recent Documents</p>
              {recentDocs.length === 0 ? (
                <p className="px-3 text-xs text-gray-500 italic py-1">No recent documents</p>
              ) : (
                <div className="space-y-0.5">
                  {recentDocs.slice(0, 8).map((d) => (
                    <Link key={d.id} to={`/documents/${d.id}`}
                      className="block px-3 py-1.5 text-sm text-gray-700 hover:bg-gray-100 rounded truncate">
                      📄 {d.title || 'Untitled'}
                    </Link>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-14 flex-shrink-0 border-b border-gray-200 bg-white flex items-center px-6 gap-6">
          <Link to="/workspaces" className="flex items-center gap-2 flex-shrink-0">
            <div className="w-8 h-8 rounded bg-blue-600 flex items-center justify-center text-white font-bold text-lg">C</div>
            <span className="font-semibold text-gray-900">CollabSpace</span>
          </Link>
          <div ref={searchContainerRef} className="flex-1 flex justify-center max-w-2xl mx-auto relative">
            <input type="search" placeholder="Search documents..." value={searchQuery}
              onChange={(e) => {
                setSearchQuery(e.target.value);
                setShowSearchDropdown(true);
              }}
              onFocus={() => setShowSearchDropdown(true)}
              className="w-full px-4 py-2.5 bg-gray-50 border border-gray-200 rounded-lg text-sm text-gray-900 placeholder-gray-500 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent focus:bg-white" />
            {showSearchDropdown && searchQuery.trim() && (
              <div className="absolute left-0 right-0 top-full mt-1 bg-white border border-gray-200 rounded-lg shadow-xl z-50 max-h-96 overflow-y-auto p-2">
                {searchResults === null ? (
                  <p className="text-sm text-gray-500 p-3 text-center">Searching...</p>
                ) : searchResults.length === 0 ? (
                  <p className="text-sm text-gray-500 p-3 text-center">No documents found matching "{searchQuery}"</p>
                ) : (
                  <div className="space-y-1">
                    {searchResults.map((d) => (
                      <Link key={d.id} to={`/documents/${d.id}`}
                        className="flex flex-col px-4 py-2.5 rounded-md hover:bg-gray-50 transition-colors text-left">
                        <span className="text-sm font-semibold text-gray-900">{d.title}</span>
                        <span className="text-xs text-gray-500 mt-0.5">
                          {d.workspaceName} • Owner: {d.ownerName}
                          {!d.canView && <span className="ml-2 text-yellow-600 bg-yellow-50 px-1 py-0.2 rounded font-medium">Request Access</span>}
                        </span>
                      </Link>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
          <div className="flex items-center gap-2 flex-shrink-0">
            {prependCreateLink && <Link to={createHref} className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700">+ Create</Link>}
            {headerRight}
            {!headerRight && !prependCreateLink && <Link to={createHref} className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700">+ Create</Link>}

            <div className="relative">
              <button 
                onClick={() => setShowNotifications(prev => !prev)} 
                className="relative p-2 rounded-lg text-gray-500 hover:text-blue-600 hover:bg-gray-50 transition-all duration-200 focus:outline-none"
                title="Notifications"
              >
                <svg className="w-5 h-5 transition-transform duration-300 hover:scale-110 active:scale-95" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
                </svg>
                {totalNotifications > 0 && (
                  <span className="absolute top-1.5 right-1.5 flex h-4 w-4 items-center justify-center rounded-full bg-red-500 text-[9px] font-bold text-white ring-2 ring-white animate-pulse">
                    {totalNotifications}
                  </span>
                )}
              </button>
              {showNotifications && (
                <div className="absolute right-0 mt-2 w-80 bg-white border border-gray-100 rounded-xl shadow-xl z-50 p-4 ring-1 ring-black/5">
                  <div className="flex items-center justify-between border-b border-gray-50 pb-2 mb-2">
                    <h4 className="font-semibold text-gray-900 text-sm">Notifications</h4>
                    {totalNotifications > 0 && (
                      <span className="text-[10px] font-semibold bg-blue-50 text-blue-600 px-2 py-0.5 rounded-full">
                        {pendingIncoming > 0 && unreadApprovedMine > 0 
                          ? `${pendingIncoming} pending, ${unreadApprovedMine} new`
                          : pendingIncoming > 0 
                          ? `${pendingIncoming} pending`
                          : `${unreadApprovedMine} new`}
                      </span>
                    )}
                  </div>
                  {notifications.length === 0 && myRequests.length === 0 && (
                    <div className="flex flex-col items-center justify-center py-6 text-center">
                      <svg className="w-8 h-8 text-gray-300 mb-2" fill="none" stroke="currentColor" strokeWidth="1.5" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" d="M14.857 17.082a23.848 23.848 0 005.454-1.31A8.967 8.967 0 0118 9.75v-.7V9A6 6 0 006 9v.75a8.967 8.967 0 01-2.312 6.022c1.733.64 3.56 1.085 5.455 1.31m5.714 0a24.255 24.255 0 01-5.714 0m5.714 0a3 3 0 11-5.714 0" />
                      </svg>
                      <p className="text-xs text-gray-400 font-medium">All caught up!</p>
                    </div>
                  )}
                  {notifications.length > 0 && (
                    <div className="max-h-60 overflow-y-auto divide-y divide-gray-50 mb-2">
                      <div className="text-[10px] font-semibold text-gray-400 uppercase tracking-wider py-1.5">Access Requests</div>
                      {notifications.map((n) => (
                        <div key={n.id} className="py-2.5">
                          <p className="text-xs text-gray-800"><span className="font-semibold text-gray-900">{n.requestedByName}</span> wants <span className="font-semibold text-blue-600">{n.requestedRole}</span> access</p>
                          <p className="text-[11px] text-gray-400 mt-0.5 truncate">{n.documentTitle}</p>
                          {n.status === 'PENDING' && (
                            <div className="flex gap-2 mt-2">
                              <button 
                                disabled={processingId === n.id} 
                                onClick={() => handleApprove(n.id, n.requestedRole)} 
                                className="flex-1 px-2.5 py-1 text-xs font-semibold bg-green-50 text-green-700 hover:bg-green-100 hover:text-green-800 transition-colors rounded-md text-center disabled:opacity-50"
                              >
                                Approve
                              </button>
                              <button 
                                disabled={processingId === n.id} 
                                onClick={() => handleReject(n.id)} 
                                className="flex-1 px-2.5 py-1 text-xs font-semibold bg-red-50 text-red-700 hover:bg-red-100 hover:text-red-800 transition-colors rounded-md text-center disabled:opacity-50"
                              >
                                Reject
                              </button>
                            </div>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                  {myRequests.length > 0 && (
                    <div className="max-h-60 overflow-y-auto divide-y divide-gray-50 border-t border-gray-50 pt-2">
                      <div className="text-[10px] font-semibold text-gray-400 uppercase tracking-wider py-1.5">My Sent Requests</div>
                      {myRequests.map((r) => (
                        <div key={r.id} className="flex justify-between items-center py-2">
                          <div className="min-w-0 flex-1 pr-2 flex items-center gap-1.5">
                            {!seenRequestIds.includes(String(r.id)) && (r.status === 'APPROVED' || r.status === 'REJECTED') && (
                              <span className="inline-block w-2 h-2 rounded-full bg-blue-500 flex-shrink-0 animate-pulse" title="New notification" />
                            )}
                            <p className="text-xs text-gray-800 truncate font-medium">{r.documentTitle}</p>
                          </div>
                          <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${r.status === 'APPROVED' ? 'bg-green-50 text-green-700' : r.status === 'REJECTED' ? 'bg-red-50 text-red-700' : 'bg-yellow-50 text-yellow-700'}`}>{r.status}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>

            <div className="relative">
              <button onClick={() => setShowUserMenu(prev => !prev)} className="w-8 h-8 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-sm font-semibold">
                {(user?.username || 'U').charAt(0).toUpperCase()}
              </button>
              {showUserMenu && (
                <div className="absolute right-0 mt-2 w-36 bg-white border border-gray-200 rounded-md shadow-lg z-50">
                  <button onClick={handleLogout} className="w-full text-left px-4 py-2 text-sm text-red-600 hover:bg-gray-50">Logout</button>
                </div>
              )}
            </div>
          </div>
        </header>

        {showPageHeader && (
          <div className="px-6 py-2 border-b border-gray-100 flex items-center gap-4 text-sm text-gray-500">
            <span className="flex items-center gap-1.5">
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" /></svg>
              Document
            </span>
            <span>{pageUpdatedAt || 'Edited just now'}</span>
          </div>
        )}

        <main className="flex-1 overflow-auto">{children}</main>
      </div>
    </div>
  );
}

export function addToRecentDocuments(doc) {
  if (!doc?.id) return;
  let list = JSON.parse(localStorage.getItem('collab_recent_docs') || '[]');
  list = list.filter((d) => d.id !== doc.id);
  list.unshift({ id: doc.id, title: doc.title, workspaceId: doc.workspaceId });
  localStorage.setItem('collab_recent_docs', JSON.stringify(list.slice(0, 20)));
}
