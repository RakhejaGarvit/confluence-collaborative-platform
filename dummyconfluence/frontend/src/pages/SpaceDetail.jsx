import { useEffect, useState, useMemo } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { pagesAPI } from '../api/pages';
import { accessRequestsAPI } from '../api/pages';

import { spacesAPI } from '../api/spaces';
import { useSearchStore } from '../store/searchStore';
import ConfluenceLayout from '../components/ConfluenceLayout';

const SpaceDetail = () => {
  const { spaceId } = useParams();
  const navigate = useNavigate();
  const [space, setSpace] = useState(null);
  const [pages, setPages] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newPage, setNewPage] = useState({ title: '', content: '{}', parentId: null });
  const searchQuery = useSearchStore((s) => s.searchQuery);
  const searchResults = useSearchStore((s) => s.searchResults);

  const displayPages = useMemo(() => {
    if (!searchQuery.trim()) return pages;
    if (searchResults === null) return pages;
    const inSpace = searchResults.filter((p) => p.spaceId === Number(spaceId));
    return inSpace.length > 0 ? inSpace : pages;
  }, [pages, searchQuery, searchResults, spaceId]);

  useEffect(() => {
    loadSpace();
    loadPages();
  }, [spaceId]);

  const loadSpace = async () => {
    try {
      const response = await spacesAPI.getById(spaceId);
      setSpace(response.data);
    } catch (err) {
      console.error('Failed to load space:', err);
    }
  };

  const loadPages = async () => {
    try {
      const response = await pagesAPI.getRootPages(spaceId);
      setPages(response.data);
    } catch (err) {
      console.error('Failed to load pages:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreatePage = async (e) => {
    e.preventDefault();
    try {
      const response = await pagesAPI.create({
        ...newPage,
        spaceId: parseInt(spaceId),
      });
      setShowCreateModal(false);
      setNewPage({ title: '', content: '{}', parentId: null });
      navigate(`/pages/${response.data.id}`);
    } catch (err) {
      alert(err.response?.data?.error || 'Failed to create page');
    }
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
      <ConfluenceLayout headerRight={headerRight}>
        <div className="p-8 flex items-center justify-center">Loading...</div>
      </ConfluenceLayout>
    );
  }

  return (
    <ConfluenceLayout headerRight={headerRight}>
      <div className="max-w-5xl mx-auto px-6 py-8">
        <div className="flex justify-between items-center mb-6">
          <div className="flex items-center gap-4">
            <Link to="/spaces" className="text-gray-500 hover:text-gray-700 text-sm">
              ← Spaces
            </Link>
            <h2 className="text-2xl font-bold text-gray-900">{space?.name}</h2>
          </div>
          <button
            onClick={() => setShowCreateModal(true)}
            className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
          >
            Create Page
          </button>
        </div>

        <div className="space-y-2">
          {displayPages.map((page) => (
            <Link
              key={page.id}
              to={`/pages/${page.id}`}
              className="block bg-white p-4 rounded-lg border border-gray-200 hover:border-blue-300 hover:shadow-sm transition-shadow"
            >
              <h3 className="text-lg font-semibold text-gray-900">{page.title}</h3>
              <p className="text-sm text-gray-500">
                {page.lastEditedByName && page.lastEditedAt
                  ? `Last edited by ${page.lastEditedByName} at ${new Date(page.lastEditedAt).toLocaleString()}`
                  : `Updated ${new Date(page.updatedAt).toLocaleDateString()}`}
              </p>
            </Link>
          ))}
        </div>

        {displayPages.length === 0 && (
          <div className="text-center py-16 bg-gray-50 rounded-lg border border-gray-200">
            <p className="text-gray-500 mb-4">No pages yet.</p>
            <button
              onClick={() => setShowCreateModal(true)}
              className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
            >
              Create your first page
            </button>
          </div>
        )}
      </div>

      {showCreateModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Create New Page</h3>
            <form onSubmit={handleCreatePage}>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700">Title</label>
                  <input
                    type="text"
                    required
                    className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newPage.title}
                    onChange={(e) => setNewPage({ ...newPage, title: e.target.value })}
                  />
                </div>
              </div>
              <div className="mt-6 flex justify-end gap-3">
                <button
                  type="button"
                  onClick={() => setShowCreateModal(false)}
                  className="px-4 py-2 border border-gray-300 rounded-md text-gray-700 hover:bg-gray-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
                >
                  Create
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </ConfluenceLayout>
  );
};

export default SpaceDetail;
