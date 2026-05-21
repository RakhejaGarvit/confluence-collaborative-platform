import { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { documentsAPI, accessRequestsAPI } from '../api/documents';
import { commentsAPI } from '../api/comments';
import { versionsAPI } from '../api/versions';
import { connectWebSocket, disconnectWebSocket, sendDocumentUpdate } from '../websocket/websocket';
import { useAuthStore } from '../store/authStore';
import AppLayout, { addToRecentDocuments } from '../components/AppLayout';
import TipTapEditor from '../editor/TipTapEditor';

const DocumentEditor = () => {
  const { documentId } = useParams();
  const navigate = useNavigate();
  const [doc, setDoc] = useState(null);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [comments, setComments] = useState([]);
  const [versions, setVersions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [showComments, setShowComments] = useState(false);
  const [showVersions, setShowVersions] = useState(false);
  const [showShareModal, setShowShareModal] = useState(false);
  const [showMoreMenu, setShowMoreMenu] = useState(false);
  const [newComment, setNewComment] = useState({ content: '', selectedText: '' });
  const autoSaveTimerRef = useRef(null);
  const lastSavedContentRef = useRef('');
  const user = useAuthStore((state) => state.user);
  const [showAccessMenu, setShowAccessMenu] = useState(false);
  const [accessRequests, setAccessRequests] = useState([]);
  const [activeUsers, setActiveUsers] = useState([]);
  const [typingUsers, setTypingUsers] = useState([]);
  const typingTimeoutRef = useRef(null);
  const contentDebounceRef = useRef(null);
  const [processingRequestId, setProcessingRequestId] = useState(null);
  const [isStarred, setIsStarred] = useState(false);
  const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

  useEffect(() => {
    if (!user) return;
    loadDocument();
  }, [documentId, user]);

  useEffect(() => {
    if (!user) return;
    const userId = user.id || user.userId;
    const notifTopic = `/topic/notifications/${userId}`;
    const handleNotification = (msg) => {
      loadDocument();
    };
    connectWebSocket(notifTopic, handleNotification);
    return () => {
      disconnectWebSocket(notifTopic, handleNotification);
    };
  }, [user, documentId]);

  useEffect(() => {
    if (!doc || !doc.canView) return;
    loadComments();
    loadVersions();
    connectWebSocket(`/topic/document/${documentId}`, handleWebSocketMessage, handleWebSocketError);
    return () => {
      disconnectWebSocket(`/topic/document/${documentId}`);
    };
  }, [doc?.id, doc?.canView]);

  useEffect(() => {
    if (!doc || !doc.canView || !doc.canEdit) return;
    if (autoSaveTimerRef.current) clearInterval(autoSaveTimerRef.current);
    autoSaveTimerRef.current = setInterval(() => {
      if (content && content !== lastSavedContentRef.current) handleAutoSave();
    }, 8000);
    return () => { if (autoSaveTimerRef.current) clearInterval(autoSaveTimerRef.current); };
  }, [content, title, doc]);

  useEffect(() => {
    if (!documentId) return;
    const starred = JSON.parse(localStorage.getItem('collab_starred_docs') || '[]');
    setIsStarred(starred.some(d => d.id === Number(documentId)));
  }, [documentId]);

  const toggleStar = () => {
    if (!doc) return;
    let starred = JSON.parse(localStorage.getItem('collab_starred_docs') || '[]');
    const isCurrentlyStarred = starred.some(d => d.id === Number(documentId));
    if (isCurrentlyStarred) {
      starred = starred.filter(d => d.id !== Number(documentId));
      setIsStarred(false);
    } else {
      starred.unshift({ id: Number(documentId), title: doc.title, workspaceId: doc.workspaceId });
      setIsStarred(true);
    }
    localStorage.setItem('collab_starred_docs', JSON.stringify(starred));
  };

  const loadDocument = async () => {
    try {
      const response = await documentsAPI.getById(documentId);
      const d = response.data?.data || response.data;
      setDoc(d);
      setTitle(d.title);
      setContent(d.content || '{}');
      loadAccessRequests(d);
      lastSavedContentRef.current = d.content || '{}';
      if (d.canView) {
        addToRecentDocuments({ id: d.id, title: d.title, workspaceId: d.workspaceId });
      }
    } catch (err) {
      if (err.response?.status === 403) setDoc(null);
      console.error('Failed to load document:', err);
    } finally {
      setLoading(false);
    }
  };

  const loadComments = async () => {
    try {
      const response = await commentsAPI.getByDocument(documentId);
      setComments(response.data?.data || response.data);
    } catch (err) { console.error('Failed to load comments:', err); }
  };

  const loadVersions = async () => {
    try {
      const response = await versionsAPI.getByDocument(documentId);
      setVersions(response.data?.data || response.data);
    } catch (err) { console.error('Failed to load versions:', err); }
  };

  const loadAccessRequests = async (docData) => {
    if (!docData?.isAdmin || !docData?.canView) return;
    try {
      const res = await fetch(`${API_BASE}/documents/${documentId}/access-requests`, {
        headers: { Authorization: `Bearer ${localStorage.getItem('accessToken')}` },
      });
      if (!res.ok) throw new Error('Failed to fetch');
      const data = await res.json();
      setAccessRequests(data?.data || data);
    } catch (err) { console.error('Failed to load access requests', err); }
  };

  const handleAutoSave = async () => {
    if (!doc || saving || !doc.canEdit) return;
    setSaving(true);
    try {
      await documentsAPI.update(documentId, { title, content, workspaceId: doc.workspaceId });
      lastSavedContentRef.current = content;
      sendDocumentUpdate(parseInt(documentId), content, title, user.id || user.userId, user.username, 'content');
    } catch (err) { console.error('Auto-save failed:', err); }
    finally { setSaving(false); }
  };

  const handleWebSocketMessage = (update) => {
    if (update.type === 'ACCESS_REVOKED') {
      if (update.documentId === parseInt(documentId)) { alert('Your access has been revoked.'); navigate('/workspaces'); }
      return;
    }
    if (update.type === 'ACCESS_UPDATED') {
      if (update.documentId === parseInt(documentId)) loadDocument();
      return;
    }
    if (update.type === 'VIEWERS') {
      const others = update.viewers.filter(name => name !== user.username);
      setActiveUsers(others.map((name, i) => ({ userId: i, username: name })));
      return;
    }
    const uid = user.id || user.userId;
    if (update.userId === uid) return;
    if (update.type === 'content' && update.content) {
      setContent(prev => { if (prev === update.content) return prev; lastSavedContentRef.current = update.content; return update.content; });
    }
    if (update.type === 'title' && update.title) setTitle(update.title);
    if (update.type === 'TYPING') {
      setTypingUsers(prev => prev.includes(update.username) ? prev : [...prev, update.username]);
      setTimeout(() => setTypingUsers(prev => prev.filter(n => n !== update.username)), 2000);
    }
  };

  const handleWebSocketError = (error) => console.error('WebSocket error:', error);

  const handleContentChange = (newContent) => {
    if (!doc?.canEdit) return;
    setContent(newContent);
    clearTimeout(typingTimeoutRef.current);
    const uid = user.id || user.userId;
    sendDocumentUpdate(parseInt(documentId), null, null, uid, user.username, 'TYPING');
    typingTimeoutRef.current = setTimeout(() => { typingTimeoutRef.current = null; }, 1500);
    if (contentDebounceRef.current) clearTimeout(contentDebounceRef.current);
    contentDebounceRef.current = setTimeout(() => {
      sendDocumentUpdate(parseInt(documentId), newContent, title, uid, user.username, 'content');
    }, 500);
  };

  const handleTitleChange = (newTitle) => {
    if (!doc?.canEdit) return;
    setTitle(newTitle);
    const uid = user.id || user.userId;
    sendDocumentUpdate(parseInt(documentId), content, newTitle, uid, user.username, 'title');
  };

  const handleUpdate = () => handleAutoSave();
  const handleClose = () => navigate(`/workspaces/${doc?.workspaceId}`);
  const handleShare = () => setShowShareModal(true);
  const handleCopyLink = () => { navigator.clipboard.writeText(window.location.href); setShowShareModal(false); };

  const handleDelete = async () => {
    if (!confirm('Delete this document? This cannot be undone.')) return;
    try {
      await documentsAPI.delete(documentId);
      const wsId = doc?.workspaceId;
      const recent = JSON.parse(localStorage.getItem('collab_recent_docs') || '[]');
      localStorage.setItem('collab_recent_docs', JSON.stringify(recent.filter(p => p.id !== Number(documentId))));
      navigate(`/workspaces/${wsId}`);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to delete document');
    }
  };

  const handleCreateComment = async () => {
    if (!newComment.content) return;
    try {
      const selection = window.getSelection();
      await commentsAPI.create({ documentId: parseInt(documentId), content: newComment.content, selectedText: selection.toString() || newComment.selectedText });
      setNewComment({ content: '', selectedText: '' });
      loadComments();
    } catch (err) { alert(err.response?.data?.message || 'Failed to create comment'); }
  };

  const handleResolveComment = async (commentId) => {
    try { await commentsAPI.resolve(commentId); loadComments(); }
    catch (err) { alert(err.response?.data?.message || 'Failed to resolve comment'); }
  };

  const handleRestoreVersion = async (versionNumber) => {
    if (!confirm('Restore this version? Current content will be saved as a new version.')) return;
    try { await versionsAPI.restore(documentId, versionNumber); loadDocument(); loadVersions(); }
    catch (err) { alert(err.response?.data?.message || 'Failed to restore version'); }
  };

  const handleAskAccess = async (role) => {
    try {
      const res = await fetch(`${API_BASE}/documents/${documentId}/request-access`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${localStorage.getItem('accessToken')}` },
        body: JSON.stringify({ role }),
      });
      if (!res.ok) {
        const errorData = await res.json();
        throw new Error(errorData?.message || 'Failed to send access request.');
      }
      setShowAccessMenu(false);
      alert(`Access request (${role}) sent to document admin`);
    } catch (error) {
      console.error(error);
      alert(error.message || 'Failed to send access request.');
    }
  };

  const approveAccess = async (requestId, role) => {
    try {
      await accessRequestsAPI.approve(requestId, role);
      setAccessRequests(prev => prev.filter(r => r.id !== requestId));
    } catch (error) { console.error('Approve failed:', error); alert('Failed to approve'); }
  };

  const rejectAccess = async (requestId) => {
    try {
      await accessRequestsAPI.reject(requestId);
      setAccessRequests(prev => prev.filter(r => r.id !== requestId));
    } catch (error) { console.error('Reject failed:', error); alert('Failed to reject'); }
  };

  const headerRight = doc ? (
    <>
      {doc.canEdit && (
        <button onClick={handleUpdate} disabled={saving}
          className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700 disabled:opacity-70">
          {saving ? 'Saving...' : 'Update'}
        </button>
      )}
      <button onClick={handleClose} className="h-9 px-4 rounded-md text-gray-700 text-sm font-medium hover:text-gray-900">Close</button>
      {doc.canEdit && (
        <button onClick={handleShare}
          className="h-9 px-4 rounded-md bg-white border border-gray-300 text-gray-700 text-sm font-medium hover:bg-gray-50 flex items-center gap-1.5">
          Share
        </button>
      )}
      {doc.isAdmin && (
        <button onClick={handleDelete}
          className="h-9 w-9 rounded-md text-gray-600 hover:bg-gray-100 hover:text-gray-900 flex items-center justify-center" title="Delete">
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" /></svg>
        </button>
      )}
      <div className="relative">
        <button onClick={() => setShowMoreMenu(!showMoreMenu)} className="h-9 w-9 rounded-md text-gray-600 hover:bg-gray-100 flex items-center justify-center">
          <svg className="w-4 h-4" fill="currentColor" viewBox="0 0 24 24"><circle cx="12" cy="5" r="1.5" /><circle cx="12" cy="12" r="1.5" /><circle cx="12" cy="19" r="1.5" /></svg>
        </button>
        {showMoreMenu && (
          <>
            <div className="fixed inset-0 z-10" onClick={() => setShowMoreMenu(false)} />
            <div className="absolute right-0 top-full mt-1 w-48 py-1 bg-white border border-gray-200 rounded-lg shadow-lg z-20">
              <button onClick={() => { setShowComments(!showComments); setShowMoreMenu(false); }} className="w-full px-4 py-2 text-left text-sm text-gray-700 hover:bg-gray-100">
                Comments ({comments.filter(c => !c.resolved).length})
              </button>
              <button onClick={() => { setShowVersions(!showVersions); setShowMoreMenu(false); }} className="w-full px-4 py-2 text-left text-sm text-gray-700 hover:bg-gray-100">
                Version history
              </button>
            </div>
          </>
        )}
      </div>
    </>
  ) : null;

  if (loading) return <AppLayout><div className="p-8 flex items-center justify-center">Loading document...</div></AppLayout>;

  if (!doc || doc.canView === false) {
    return (
      <AppLayout>
        <div className="p-8 max-w-xl mx-auto text-center py-20 bg-white border border-gray-100 rounded-2xl shadow-sm mt-10">
          <div className="w-16 h-16 bg-blue-50 text-blue-600 rounded-full flex items-center justify-center mx-auto mb-4">
            <svg className="w-8 h-8" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" /></svg>
          </div>
          <h2 className="text-2xl font-bold text-gray-900 mb-2">{doc ? doc.title : 'Document Restricted'}</h2>
          <p className="text-gray-600 mb-6">
            {doc ? `You don't have access to this document. Request access from the owner (${doc.ownerName}).` : 'Document not found or you do not have access.'}
          </p>
          <div className="relative inline-block">
            <button onClick={() => setShowAccessMenu(p => !p)} className="px-5 py-2.5 bg-blue-600 text-white rounded-lg font-medium hover:bg-blue-700 transition shadow-sm">
              Request Access
            </button>
            {showAccessMenu && (
              <div className="absolute left-1/2 -translate-x-1/2 mt-2 w-48 bg-white border border-gray-200 rounded-lg shadow-lg z-50 overflow-hidden py-1">
                <button onClick={() => handleAskAccess('VIEWER')} className="w-full px-4 py-2 text-left text-sm text-gray-700 hover:bg-gray-50 font-medium">Request View Access</button>
                <button onClick={() => handleAskAccess('EDITOR')} className="w-full px-4 py-2 text-left text-sm text-gray-700 hover:bg-gray-50 font-medium">Request Edit Access</button>
              </div>
            )}
          </div>
        </div>
      </AppLayout>
    );
  }

  const updatedAt = doc.lastEditedAt ? new Date(doc.lastEditedAt) : doc.updatedAt ? new Date(doc.updatedAt) : null;
  const updatedAtStr = updatedAt ? updatedAt.toLocaleString() : 'Edited just now';

  return (
    <AppLayout headerRight={headerRight} showPageHeader pageTitle={title} pageUpdatedAt={updatedAtStr}
      pageAuthor={user?.username} prependCreateLink createHref={doc?.workspaceId ? `/workspaces/${doc.workspaceId}` : '/workspaces'}>
      <div className="max-w-4xl mx-auto px-6 py-8">
        <h1 className="text-3xl font-bold text-gray-900 mb-2 border-0 outline-none focus:ring-0 bg-transparent w-full" style={{ minHeight: '2.5rem' }}>
          <input type="text" value={title} disabled={!doc.canEdit} onChange={(e) => handleTitleChange(e.target.value)}
            placeholder="Document title"
            className={`w-full text-3xl font-bold text-gray-900 border-0 outline-none focus:ring-0 bg-transparent p-0 ${!doc.canEdit ? 'cursor-not-allowed opacity-70' : ''}`} />
        </h1>
        <div className="flex items-center gap-2 text-sm text-gray-500 mb-8">
          <div className="w-6 h-6 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-xs font-semibold">
            {(user?.username || 'U').charAt(0).toUpperCase()}
          </div>
          <span>By {doc.ownerName || user?.username || 'Unknown'}</span>
          {(doc.lastEditedByName || doc.lastEditedAt) && (
            <span className="text-gray-400">
              • Last edited by {doc.lastEditedByName || doc.updatedByName} at {doc.lastEditedAt ? new Date(doc.lastEditedAt).toLocaleString() : (doc.updatedAt ? new Date(doc.updatedAt).toLocaleString() : '')}
            </span>
          )}
          <button onClick={toggleStar} className="ml-3 inline-flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded border border-gray-200 hover:border-yellow-400 hover:bg-yellow-50/50 bg-white transition-all shadow-sm focus:outline-none" title={isStarred ? "Unstar document" : "Star document"}>
            <span className={isStarred ? "text-yellow-500 text-sm font-bold" : "text-gray-400 text-sm"}>
              {isStarred ? '★' : '☆'}
            </span>
            <span className="text-gray-600">{isStarred ? 'Starred' : 'Star'}</span>
          </button>
          {!doc.canEdit && (
            <div className="ml-2 flex items-center gap-2">
              <span className="px-2 py-0.5 text-xs rounded bg-gray-200 text-gray-700">View only</span>
              {!doc.isAdmin && <button onClick={() => handleAskAccess('EDITOR')} className="px-2 py-0.5 text-xs rounded bg-yellow-500 text-white hover:bg-yellow-600">Request Edit Access</button>}
            </div>
          )}
          <div className="mt-2 flex items-center gap-4 text-sm text-gray-500">
            <span>{activeUsers.length + 1} users viewing</span>
            <div className="flex items-center gap-2">
              {activeUsers.map(u => (
                <div key={u.userId} className="w-7 h-7 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-xs font-semibold" title={u.username}>
                  {u.username.charAt(0).toUpperCase()}
                </div>
              ))}
            </div>
            {typingUsers.length > 0 && (
              <span className="text-blue-600 animate-pulse">
                {typingUsers.join(', ')} {typingUsers.length === 1 ? 'is' : 'are'} typing...
              </span>
            )}
          </div>
        </div>

        <TipTapEditor content={content ? JSON.parse(content) : null} onChange={handleContentChange} editable={Boolean(doc.canEdit)} />

        {doc.isAdmin && accessRequests.length > 0 && (
          <div className="mt-6 border rounded-lg p-4 bg-yellow-50">
            <h3 className="font-semibold mb-3">Access Requests</h3>
            {accessRequests.map((r) => (
              <div key={r.id} className="flex justify-between items-center mb-2 text-sm">
                <span>{r.requestedByName} requested <b>{r.requestedRole}</b> access</span>
                <div className="flex gap-2">
                  <button disabled={processingRequestId === r.id}
                    onClick={async () => { setProcessingRequestId(r.id); await approveAccess(r.id, r.requestedRole); setProcessingRequestId(null); }}
                    className="px-3 py-1 text-green-700 bg-green-100 rounded disabled:opacity-50">Approve</button>
                  <button disabled={processingRequestId === r.id}
                    onClick={async () => { setProcessingRequestId(r.id); await rejectAccess(r.id); setProcessingRequestId(null); }}
                    className="px-3 py-1 text-red-700 bg-red-100 rounded disabled:opacity-50">Reject</button>
                </div>
              </div>
            ))}
          </div>
        )}

        {(showComments || showVersions) && (
          <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
            {showComments && (
              <div className="bg-white p-4 rounded-lg border border-gray-200">
                <h3 className="text-lg font-semibold mb-4">Comments</h3>
                <div className="space-y-4 mb-4">
                  {comments.map((c) => (
                    <div key={c.id} className={`p-3 rounded ${c.resolved ? 'bg-gray-50' : 'bg-blue-50'}`}>
                      <div className="flex justify-between mb-2">
                        <span className="text-sm font-medium">{c.createdByName}</span>
                        {!c.resolved && <button onClick={() => handleResolveComment(c.id)} className="text-xs text-blue-600">Resolve</button>}
                      </div>
                      {c.selectedText && <div className="text-xs text-gray-600 mb-2 italic">"{c.selectedText}"</div>}
                      <p className="text-sm">{c.content}</p>
                    </div>
                  ))}
                </div>
                <textarea className="w-full p-2 border rounded mb-2 text-sm" rows={3} placeholder="Add a comment..."
                  value={newComment.content} onChange={(e) => setNewComment({ ...newComment, content: e.target.value })} />
                <button onClick={handleCreateComment} className="px-4 py-2 bg-blue-600 text-white rounded text-sm hover:bg-blue-700">Add Comment</button>
              </div>
            )}
            {showVersions && (
              <div className="bg-white p-4 rounded-lg border border-gray-200">
                <h3 className="text-lg font-semibold mb-4">Version history</h3>
                <div className="space-y-2">
                  {versions.map((v) => (
                    <div key={v.id} className="p-3 border rounded flex justify-between items-center">
                      <div>
                        <div className="font-medium">Version {v.versionNumber}</div>
                        <div className="text-xs text-gray-500">{new Date(v.createdAt).toLocaleString()} by {v.createdByName}</div>
                      </div>
                      <button onClick={() => handleRestoreVersion(v.versionNumber)} className="text-xs text-blue-600 hover:text-blue-800">Restore</button>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      {showShareModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Share</h3>
            <p className="text-sm text-gray-600 mb-4">Anyone with the link can view this document.</p>
            <div className="flex gap-2">
              <input type="text" readOnly value={typeof window !== 'undefined' ? window.location.href : ''} className="flex-1 px-3 py-2 border rounded text-sm" />
              <button onClick={handleCopyLink} className="px-4 py-2 bg-blue-600 text-white rounded text-sm hover:bg-blue-700">Copy link</button>
            </div>
            <button onClick={() => setShowShareModal(false)} className="mt-4 w-full py-2 border rounded text-sm hover:bg-gray-50">Close</button>
          </div>
        </div>
      )}
    </AppLayout>
  );
}

export default DocumentEditor;
