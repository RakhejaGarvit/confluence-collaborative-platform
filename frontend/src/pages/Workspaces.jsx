import { useEffect, useState, useMemo } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { workspacesAPI } from '../api/workspaces';
import { useAuthStore } from '../store/authStore';
import { useSearchStore } from '../store/searchStore';
import AppLayout from '../components/AppLayout';

const Workspaces = () => {
  const [workspaces, setWorkspaces] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newWs, setNewWs] = useState({ name: '', key: '', description: '' });
  const navigate = useNavigate();
  const location = useLocation();
  const searchQuery = useSearchStore((s) => s.searchQuery);

  const query = new URLSearchParams(location.search);
  const filter = query.get('filter') || 'workspaces';

  const [recentDocs, setRecentDocs] = useState([]);
  const [starredDocs, setStarredDocs] = useState([]);

  // Sort workspaces: matches first, highlight them
  const sortedWorkspaces = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return workspaces;
    const matches = [];
    const rest = [];
    workspaces.forEach((ws) => {
      if (ws.name?.toLowerCase().includes(q) || ws.key?.toLowerCase().includes(q)) {
        matches.push(ws);
      } else {
        rest.push(ws);
      }
    });
    return [...matches, ...rest];
  }, [workspaces, searchQuery]);

  const isWsMatch = (ws) => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return false;
    return ws.name?.toLowerCase().includes(q) || ws.key?.toLowerCase().includes(q);
  };

  const highlightText = (text) => {
    const q = searchQuery.trim();
    if (!q || !text) return text;
    const idx = text.toLowerCase().indexOf(q.toLowerCase());
    if (idx === -1) return text;
    const before = text.slice(0, idx);
    const match = text.slice(idx, idx + q.length);
    const after = text.slice(idx + q.length);
    return (
      <>
        {before}
        <span className="bg-yellow-200 text-yellow-900 px-0.5 rounded">{match}</span>
        {after}
      </>
    );
  };

  const loadWorkspaces = async () => {
    setLoading(true);
    try {
      const response = await workspacesAPI.getAll();
      setWorkspaces(response.data?.data || response.data);
    } catch (err) {
      console.error('Failed to load workspaces:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (filter === 'recent') {
      const recent = JSON.parse(localStorage.getItem('collab_recent_docs') || '[]');
      setRecentDocs(recent);
      setLoading(false);
    } else if (filter === 'starred') {
      const starred = JSON.parse(localStorage.getItem('collab_starred_docs') || '[]');
      setStarredDocs(starred);
      setLoading(false);
    } else {
      loadWorkspaces();
    }
  }, [filter]);

  const handleCreateWorkspace = async (e) => {
    e.preventDefault();
    try {
      const response = await workspacesAPI.create(newWs);
      const ws = response.data?.data || response.data;
      setWorkspaces([...workspaces, ws]);
      setShowCreateModal(false);
      setNewWs({ name: '', key: '', description: '' });
      navigate(`/workspaces/${ws.id}`);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create workspace');
    }
  };

  const headerRight = (
    <button type="button" onClick={() => setShowCreateModal(true)}
      className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700">
      + Create
    </button>
  );

  if (loading) {
    return (
      <AppLayout headerRight={headerRight}>
        <div className="p-8 flex items-center justify-center">Loading...</div>
      </AppLayout>
    );
  }

  const q = searchQuery.trim().toLowerCase();

  return (
    <AppLayout headerRight={headerRight}>
      <div className="max-w-5xl mx-auto px-6 py-8">
        {filter === 'workspaces' && (
          <>
            <div className="flex justify-between items-center mb-6">
              <h2 className="text-2xl font-bold text-gray-900">Workspaces</h2>
              <button onClick={() => setShowCreateModal(true)}
                className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700">
                + Create Workspace
              </button>
            </div>

            {q && (
              <div className="mb-4 px-4 py-2.5 bg-blue-50 border border-blue-200 rounded-lg flex items-center gap-2 text-sm">
                <svg className="w-4 h-4 text-blue-500 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" /></svg>
                <span className="text-blue-700">
                  {sortedWorkspaces.filter(ws => isWsMatch(ws)).length > 0 ? (
                    <><strong>{sortedWorkspaces.filter(ws => isWsMatch(ws)).length}</strong> workspace{sortedWorkspaces.filter(ws => isWsMatch(ws)).length !== 1 ? 's' : ''} matching "<strong>{searchQuery.trim()}</strong>"</>
                  ) : (
                    <>No workspaces matching "<strong>{searchQuery.trim()}</strong>"</>
                  )}
                </span>
              </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {sortedWorkspaces.map((ws) => {
                const matched = isWsMatch(ws);
                return (
                  <Link key={ws.id} to={`/workspaces/${ws.id}`}
                    className={`block p-6 rounded-lg border transition-all ${
                      matched
                        ? 'bg-blue-50 border-blue-400 shadow-md ring-2 ring-blue-200'
                        : 'bg-white border-gray-200 hover:border-blue-300 hover:shadow-md'
                    }`}>
                    <h3 className={`text-lg font-semibold mb-2 ${matched ? 'text-blue-800' : 'text-gray-900'}`}>
                      {highlightText(ws.name)}
                    </h3>
                    <p className="text-sm text-gray-500 mb-2">Key: {highlightText(ws.key)}</p>
                    {ws.description && <p className="text-sm text-gray-600">{ws.description}</p>}
                  </Link>
                );
              })}
            </div>

            {workspaces.length === 0 && (
              <div className="text-center py-16 bg-gray-50 rounded-lg border border-gray-200">
                <p className="text-gray-500 mb-4">No workspaces yet.</p>
                <button onClick={() => setShowCreateModal(true)}
                  className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700">
                  Create your first workspace
                </button>
              </div>
            )}
          </>
        )}

        {filter === 'recent' && (
          <>
            <div className="flex justify-between items-center mb-6">
              <h2 className="text-2xl font-bold text-gray-900 font-sans tracking-tight">Recently Viewed</h2>
            </div>
            <div className="bg-white border border-gray-200 rounded-lg overflow-hidden shadow-sm">
              {recentDocs.length === 0 ? (
                <div className="text-center py-16 text-gray-500">No recently viewed documents.</div>
              ) : (
                <div className="divide-y divide-gray-100">
                  {recentDocs.map((doc) => (
                    <Link key={doc.id} to={`/documents/${doc.id}`} className="block p-5 hover:bg-gray-50 transition-colors">
                      <div className="flex items-center justify-between">
                        <div>
                          <h3 className="font-semibold text-gray-900 text-base">📄 {doc.title || 'Untitled'}</h3>
                          <p className="text-xs text-gray-500 mt-1">Open this document to resume editing.</p>
                        </div>
                        <span className="text-blue-600 text-sm font-semibold hover:underline">Open →</span>
                      </div>
                    </Link>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {filter === 'starred' && (
          <>
            <div className="flex justify-between items-center mb-6">
              <h2 className="text-2xl font-bold text-gray-900 font-sans tracking-tight">Starred</h2>
            </div>
            <div className="bg-white border border-gray-200 rounded-lg overflow-hidden shadow-sm">
              {starredDocs.length === 0 ? (
                <div className="text-center py-16 text-gray-500">No starred documents. Star a document in the editor to see it here!</div>
              ) : (
                <div className="divide-y divide-gray-100">
                  {starredDocs.map((doc) => (
                    <Link key={doc.id} to={`/documents/${doc.id}`} className="block p-5 hover:bg-gray-50 transition-colors">
                      <div className="flex items-center justify-between">
                        <div>
                          <h3 className="font-semibold text-gray-900 text-base">⭐ {doc.title || 'Untitled'}</h3>
                          <p className="text-xs text-gray-500 mt-1">Starred collaboration document.</p>
                        </div>
                        <span className="text-blue-600 text-sm font-semibold hover:underline">Open →</span>
                      </div>
                    </Link>
                  ))}
                </div>
              )}
            </div>
          </>
        )}
      </div>

      {showCreateModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Create New Workspace</h3>
            <form onSubmit={handleCreateWorkspace}>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700">Name</label>
                  <input type="text" required className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newWs.name} onChange={(e) => setNewWs({ ...newWs, name: e.target.value })} />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Key</label>
                  <input type="text" required className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newWs.key} onChange={(e) => setNewWs({ ...newWs, key: e.target.value.toUpperCase().replace(/\s+/g, '') })} />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Description</label>
                  <textarea className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newWs.description} onChange={(e) => setNewWs({ ...newWs, description: e.target.value })} />
                </div>
              </div>
              <div className="mt-6 flex justify-end gap-3">
                <button type="button" onClick={() => setShowCreateModal(false)}
                  className="px-4 py-2 border border-gray-300 rounded-md text-gray-700 hover:bg-gray-50">Cancel</button>
                <button type="submit" className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700">Create</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
};

export default Workspaces;
