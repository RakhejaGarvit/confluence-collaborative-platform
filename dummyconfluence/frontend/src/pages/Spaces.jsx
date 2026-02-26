import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { spacesAPI } from '../api/spaces';
import { useAuthStore } from '../store/authStore';
import ConfluenceLayout from '../components/ConfluenceLayout';

const Spaces = () => {
  const [spaces, setSpaces] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newSpace, setNewSpace] = useState({ name: '', key: '', description: '' });
  const navigate = useNavigate();
  const user = useAuthStore((state) => state.user);

  useEffect(() => {
    loadSpaces();
  }, []);

  const loadSpaces = async () => {
    try {
      const response = await spacesAPI.getAll();
      setSpaces(response.data);
    } catch (err) {
      console.error('Failed to load spaces:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateSpace = async (e) => {
    e.preventDefault();
    try {
      const response = await spacesAPI.create(newSpace);
      setSpaces([...spaces, response.data]);
      setShowCreateModal(false);
      setNewSpace({ name: '', key: '', description: '' });
      navigate(`/spaces/${response.data.id}`);
    } catch (err) {
      alert(err.response?.data?.error || 'Failed to create space');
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
        <div className="p-8 flex items-center justify-center">Loading spaces...</div>
      </ConfluenceLayout>
    );
  }

  return (
    <ConfluenceLayout headerRight={headerRight}>
      <div className="max-w-5xl mx-auto px-6 py-8">
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-2xl font-bold text-gray-900">Spaces</h2>
          <button
            onClick={() => setShowCreateModal(true)}
            className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
          >
            + Create Space
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {spaces.map((space) => (
            <Link
              key={space.id}
              to={`/spaces/${space.id}`}
              className="block bg-white p-6 rounded-lg border border-gray-200 hover:border-blue-300 hover:shadow-md transition-shadow"
            >
              <h3 className="text-lg font-semibold text-gray-900 mb-2">{space.name}</h3>
              <p className="text-sm text-gray-500 mb-2">Key: {space.key}</p>
              {space.description && (
                <p className="text-sm text-gray-600">{space.description}</p>
              )}
            </Link>
          ))}
        </div>

        {spaces.length === 0 && (
          <div className="text-center py-16 bg-gray-50 rounded-lg border border-gray-200">
            <p className="text-gray-500 mb-4">No spaces yet.</p>
            <button
              onClick={() => setShowCreateModal(true)}
              className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
            >
              Create your first space
            </button>
          </div>
        )}
      </div>

      {showCreateModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Create New Space</h3>
            <form onSubmit={handleCreateSpace}>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700">Name</label>
                  <input
                    type="text"
                    required
                    className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newSpace.name}
                    onChange={(e) => setNewSpace({ ...newSpace, name: e.target.value })}
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Key</label>
                  <input
                    type="text"
                    required
                    className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newSpace.key}
                    onChange={(e) => setNewSpace({ ...newSpace, key: e.target.value.toUpperCase().replace(/\s+/g, '') })}
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Description</label>
                  <textarea
                    className="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2"
                    value={newSpace.description}
                    onChange={(e) => setNewSpace({ ...newSpace, description: e.target.value })}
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

export default Spaces;
