import { useEffect, useState, useMemo } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { documentsAPI } from '../api/documents';
import { workspacesAPI } from '../api/workspaces';
import { useSearchStore } from '../store/searchStore';
import AppLayout from '../components/AppLayout';

const WorkspaceDetail = () => {
  const { workspaceId } = useParams();
  const navigate = useNavigate();
  const [workspace, setWorkspace] = useState(null);
  const [documents, setDocuments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newDoc, setNewDoc] = useState({ title: '', content: '{}', parentId: null });
  const searchQuery = useSearchStore((s) => s.searchQuery);

  // Sort documents: matches first, then the rest. Never hide anything.
  const sortedDocs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return documents;
    const matches = [];
    const rest = [];
    documents.forEach((doc) => {
      if (doc.title?.toLowerCase().includes(q)) {
        matches.push(doc);
      } else {
        rest.push(doc);
      }
    });
    return [...matches, ...rest];
  }, [documents, searchQuery]);

  const isMatch = (title) => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return false;
    return title?.toLowerCase().includes(q);
  };

  useEffect(() => {
    loadWorkspace();
    loadDocuments();
  }, [workspaceId]);

  const loadWorkspace = async () => {
    try {
      const response = await workspacesAPI.getById(workspaceId);
      setWorkspace(response.data?.data || response.data);
    } catch (err) {
      console.error('Failed to load workspace:', err);
    }
  };

  const loadDocuments = async () => {
    try {
      const response = await documentsAPI.getRootDocuments(workspaceId);
      setDocuments(response.data?.data || response.data);
    } catch (err) {
      console.error('Failed to load documents:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateDocument = async (e) => {
    e.preventDefault();
    try {
      const response = await documentsAPI.create({
        ...newDoc,
        workspaceId: parseInt(workspaceId),
      });
      setShowCreateModal(false);
      setNewDoc({ title: '', content: '{}', parentId: null });
      const doc = response.data?.data || response.data;
      navigate(`/documents/${doc.id}`);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create document');
    }
  };

  // Highlight matching text in title
  const highlightTitle = (title) => {
    const q = searchQuery.trim();
    if (!q) return title;
    const idx = title.toLowerCase().indexOf(q.toLowerCase());
    if (idx === -1) return title;
    const before = title.slice(0, idx);
    const match = title.slice(idx, idx + q.length);
    const after = title.slice(idx + q.length);
    return (
      <>
        {before}
        <span className="bg-yellow-200 text-yellow-900 px-0.5 rounded">{match}</span>
        {after}
      </>
    );
  };

  const headerRight = (
    <button
      type="button"
      onClick={() => setShowCreateModal(true)}
      className="flex items-center justify-center h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
    >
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
  const matchCount = q ? sortedDocs.filter((d) => d.title?.toLowerCase().includes(q)).length : 0;

  return (
    <AppLayout headerRight={headerRight}>
      <div className="max-w-5xl mx-auto px-6 py-8">
        <div className="flex justify-between items-center mb-6">
          <div className="flex items-center gap-4">
            <Link to="/workspaces" className="text-gray-500 hover:text-gray-700 text-sm">
              ← Workspaces
            </Link>
            <h2 className="text-2xl font-bold text-gray-900">{workspace?.name}</h2>
          </div>
          <button
            onClick={() => setShowCreateModal(true)}
            className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
          >
            Create Document
          </button>
        </div>

        {q && (
          <div className="mb-4 px-4 py-2.5 bg-blue-50 border border-blue-200 rounded-lg flex items-center gap-2 text-sm">
            <svg className="w-4 h-4 text-blue-500 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" /></svg>
            <span className="text-blue-700">
              {matchCount > 0 ? (
                <><strong>{matchCount}</strong> document{matchCount !== 1 ? 's' : ''} matching "<strong>{searchQuery.trim()}</strong>"</>
              ) : (
                <>No documents matching "<strong>{searchQuery.trim()}</strong>"</>
              )}
            </span>
          </div>
        )}

        <div className="space-y-2">
          {sortedDocs.map((doc) => {
            const matched = isMatch(doc.title);
            return (
              <Link
                key={doc.id}
                to={`/documents/${doc.id}`}
                className={`block p-4 rounded-lg border transition-all ${
                  matched
                    ? 'bg-blue-50 border-blue-400 shadow-md ring-2 ring-blue-200'
                    : 'bg-white border-gray-200 hover:border-blue-300 hover:shadow-sm'
                }`}
              >
                <h3 className={`text-lg font-semibold ${matched ? 'text-blue-800' : 'text-gray-900'}`}>
                  {highlightTitle(doc.title)}
                </h3>
                <p className="text-sm text-gray-500">
                  {doc.lastEditedByName && doc.lastEditedAt
                    ? `Last edited by ${doc.lastEditedByName} at ${new Date(doc.lastEditedAt).toLocaleString()}`
                    : `Updated ${new Date(doc.updatedAt).toLocaleDateString()}`}
                </p>
              </Link>
            );
          })}
        </div>

        {documents.length === 0 && (
          <div className="text-center py-16 bg-gray-50 rounded-lg border border-gray-200">
            <p className="text-gray-500 mb-4 font-medium">No documents yet.</p>
            <button
              onClick={() => setShowCreateModal(true)}
              className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
            >
              Create your first document
            </button>
          </div>
        )}
      </div>

      {showCreateModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Create New Document</h3>
            <form onSubmit={handleCreateDocument}>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700">Title</label>
                  <input
                    type="text"
                    required
                    className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newDoc.title}
                    onChange={(e) => setNewDoc({ ...newDoc, title: e.target.value })}
                  />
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

export default WorkspaceDetail;
