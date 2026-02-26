import { useEffect, useState, useRef } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { pagesAPI } from '../api/pages';
import { commentsAPI } from '../api/comments';
import { versionsAPI } from '../api/versions';
import { connectWebSocket, disconnectWebSocket, sendPageUpdate } from '../websocket/websocket';
import { useAuthStore } from '../store/authStore';
import ConfluenceLayout, { addToRecentPages } from '../components/ConfluenceLayout';
import TipTapEditor from '../editor/TipTapEditor';

const PageEditor = () => {
  const { pageId } = useParams();
  const navigate = useNavigate();
  const [page, setPage] = useState(null);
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

const [processingRequestId, setProcessingRequestId] = useState(null);

  const [accessRequests, setAccessRequests] = useState([]);
  const [activeUsers, setActiveUsers] = useState([]);

const [typingUsers, setTypingUsers] = useState([]);

  const typingTimeoutRef = useRef(null);
  const contentDebounceRef = useRef(null);
const API_BASE = import.meta.env.VITE_API_URL || "http://localhost:8080/api";



useEffect(() => {
  if (!user) return;

  loadPage();
  loadComments();
  loadVersions();

  connectWebSocket(
    `/topic/page/${pageId}`,
    handleWebSocketMessage,
    handleWebSocketError
  );

  return () => {
    disconnectWebSocket();

    if (autoSaveTimerRef.current) {
      clearInterval(autoSaveTimerRef.current);
    }
  };

}, [pageId, user]);


  useEffect(() => {
    if (autoSaveTimerRef.current) clearInterval(autoSaveTimerRef.current);
    autoSaveTimerRef.current = setInterval(() => {
      if (content && content !== lastSavedContentRef.current && page) {
        handleAutoSave();
      }
    }, 8000);
    return () => {
      if (autoSaveTimerRef.current) clearInterval(autoSaveTimerRef.current);
    };
  }, [content, title, page]);

  const loadPage = async () => {
    try {
      const response = await pagesAPI.getById(pageId);
      setPage(response.data);
      setTitle(response.data.title);
      setContent(response.data.content || '{}');
      loadAccessRequests(response.data);


      lastSavedContentRef.current = response.data.content || '{}';
      addToRecentPages({ id: response.data.id, title: response.data.title, spaceId: response.data.spaceId });
    } catch (err) {
      if (err.response?.status === 403) {
        setPage(null);
      }
      console.error('Failed to load page:', err);
    } finally {
      setLoading(false);
    }
  };

  const loadComments = async () => {
    try {
      const response = await commentsAPI.getByPage(pageId);
      setComments(response.data);
    } catch (err) {
      console.error('Failed to load comments:', err);
    }
  };

  const loadVersions = async () => {
    try {
      const response = await versionsAPI.getByPage(pageId);
      setVersions(response.data);
    } catch (err) {
      console.error('Failed to load versions:', err);
    }
  };

const loadAccessRequests = async (pageData) => {
  if (!pageData?.isOwner) return;

  try {
    const res = await fetch(
      `${API_BASE}/pages/${pageId}/access-requests`,
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem("accessToken")}`,
        },
      }
    );

    if (!res.ok) {
      throw new Error("Failed to fetch access requests");
    }

    const data = await res.json();
    setAccessRequests(data);

  } catch (err) {
    console.error("Failed to load access requests", err);
  }
};





  const handleAutoSave = async () => {

if (!page || saving || !page.canEdit) return;
    setSaving(true);
    try {
      await pagesAPI.update(pageId, { title, content, spaceId: page.spaceId });
      lastSavedContentRef.current = content;
      sendPageUpdate(parseInt(pageId), content, title, user.id, user.username, 'content');
    } catch (err) {
      console.error('Auto-save failed:', err);
    } finally {
      setSaving(false);
    }
  };



const handleWebSocketMessage = (update) => {
// ===== ACCESS REVOKED =====
if (update.type === "ACCESS_REVOKED") {
  if (update.pageId === parseInt(pageId)) {
    alert("Your access has been revoked.");
    navigate("/spaces");
  }
  return;
}

// ===== ACCESS UPDATED (Downgrade) =====
if (update.type === "ACCESS_UPDATED") {
  if (update.pageId === parseInt(pageId)) {
    loadPage();   // reload permissions
  }
  return;
}


  // ===== VIEWERS LIST FROM BACKEND =====
  if (update.type === 'VIEWERS') {

    // remove yourself from list (UI already counts current user)
    const others = update.viewers.filter(
      name => name !== user.username
    );

    setActiveUsers(
      others.map((name, index) => ({
        userId: index,
        username: name
      }))
    );

    return;
  }

  // ignore self content update
  if (update.userId === user.id) return;

  // ===== CONTENT UPDATE =====
  if (update.type === 'content' && update.content) {
    setContent(prev => {
      if (prev === update.content) return prev;
      lastSavedContentRef.current = update.content;
      return update.content;
    });
  }

  // ===== TITLE UPDATE =====
  if (update.type === 'title' && update.title) {
    setTitle(update.title);
  }

  // ===== TYPING =====
  if (update.type === 'TYPING') {

    setTypingUsers(prev => {
      if (prev.includes(update.username)) return prev;
      return [...prev, update.username];
    });

    setTimeout(() => {
      setTypingUsers(prev =>
        prev.filter(name => name !== update.username)
      );
    }, 2000);
  }
};



  const handleWebSocketError = (error) => {
    console.error('WebSocket error:', error);
  };
const handleContentChange = (newContent) => {
  if (!page?.canEdit) return;

  setContent(newContent);

  // ---- TYPING ----
  clearTimeout(typingTimeoutRef.current);

  sendPageUpdate(
    parseInt(pageId),
    null,
    null,
    user.id,
    user.username,
    'TYPING'
  );

  typingTimeoutRef.current = setTimeout(() => {
    typingTimeoutRef.current = null;
  }, 1500);

  // ---- CONTENT (debounced 500ms) ----
  if (contentDebounceRef.current) {
    clearTimeout(contentDebounceRef.current);
  }

  contentDebounceRef.current = setTimeout(() => {
    sendPageUpdate(
      parseInt(pageId),
      newContent,
      title,
      user.id,
      user.username,
      'content'
    );
  }, 500);
};











const handleTitleChange = (newTitle) => {
  if (!page?.canEdit) return;

  setTitle(newTitle);
  sendPageUpdate(
    parseInt(pageId),
    content,
    newTitle,
    user.id,
    user.username,
    'title'
  );
};


  const handleUpdate = () => {
    handleAutoSave();
  };

  const handleClose = () => {
    navigate(`/spaces/${page?.spaceId}`);
  };

  const handleShare = () => {
    setShowShareModal(true);
  };

  const handleCopyLink = () => {
    const url = window.location.href;
    navigator.clipboard.writeText(url);
    setShowShareModal(false);
  };

  const handleDelete = async () => {
    if (!confirm('Delete this page? This cannot be undone.')) return;
    try {
      await pagesAPI.delete(pageId);
      const spaceId = page?.spaceId;
      const recent = JSON.parse(localStorage.getItem('confluence_recent_pages') || '[]');
      localStorage.setItem('confluence_recent_pages', JSON.stringify(recent.filter((p) => p.id !== Number(pageId))));
      setPage(null);
      navigate(`/spaces/${spaceId}`);
    } catch (err) {
      const msg = err.response?.data?.error || err.response?.status === 403 ? 'Only the page owner can delete this page.' : 'Failed to delete page';
      alert(msg);
    }
  };

  const handleCreateComment = async () => {
    if (!newComment.content) return;
    try {
      const selection = window.getSelection();
      const selectedText = selection.toString();
      await commentsAPI.create({
        pageId: parseInt(pageId),
        content: newComment.content,
        selectedText: selectedText || newComment.selectedText,
      });
      setNewComment({ content: '', selectedText: '' });
      loadComments();
    } catch (err) {
      alert(err.response?.data?.error || 'Failed to create comment');
    }
  };

  const handleResolveComment = async (commentId) => {
    try {
      await commentsAPI.resolve(commentId);
      loadComments();
    } catch (err) {
      alert(err.response?.data?.error || 'Failed to resolve comment');
    }
  };

  const handleRestoreVersion = async (versionNumber) => {
    if (!confirm('Restore this version? Current content will be saved as a new version.')) return;
    try {
      await versionsAPI.restore(pageId, versionNumber);
      loadPage();
      loadVersions();
    } catch (err) {
      alert(err.response?.data?.error || 'Failed to restore version');
    }
  };


const approveAccess = async (requestId, role) => {
  try {
    const res = await fetch(
      `${API_BASE}/access-requests/${requestId}/approve?role=${role}`,
      {
        method: "PUT",
        headers: {
          Authorization: `Bearer ${localStorage.getItem("accessToken")}`,
        },
      }
    );

    if (!res.ok) {
      throw new Error("Failed to approve access request");
    }

    setAccessRequests((prev) =>
      prev.filter((r) => r.id !== requestId)
    );

  } catch (error) {
    console.error("Approve failed:", error);
    alert("Failed to approve access request");
  }
};







const rejectAccess = async (requestId) => {
  try {
    const res = await fetch(
      `${API_BASE}/access-requests/${requestId}/reject`,
      {
        method: "PUT",
        headers: {
          Authorization: `Bearer ${localStorage.getItem("accessToken")}`,
        },
      }
    );

    if (!res.ok) {
      throw new Error("Failed to reject access request");
    }

    setAccessRequests((prev) =>
      prev.filter((r) => r.id !== requestId)
    );

  } catch (error) {
    console.error("Reject failed:", error);
    alert("Failed to reject access request");
  }
};
/* =============================
   OWNER REVOKE ACCESS
   ============================= */
const handleRevokeAccess = async (userId) => {
  if (!confirm("Revoke this user's access?")) return;

  try {
    await fetch(
      `${API_BASE}/pages/${pageId}/access/${userId}`,
      {
        method: "DELETE",
        headers: {
          Authorization: `Bearer ${localStorage.getItem("accessToken")}`,
        },
      }
    );

    alert("Access revoked");

    loadAccessUsers();   // better than loadPage()
  } catch (err) {
    alert("Failed to revoke access");
  }
};






  const headerRight = page ? (
    <>
      {page.canEdit && (
        <button
          onClick={handleUpdate}
          disabled={saving}
          className="h-9 px-4 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700 disabled:opacity-70"
        >
          {saving ? 'Saving...' : 'Update'}
        </button>
      )}
      <button
        onClick={handleClose}
        className="h-9 px-4 rounded-md text-gray-700 text-sm font-medium hover:text-gray-900"
      >
        Close
      </button>
      {page.canEdit && (
        <button
          onClick={handleShare}
          className="h-9 px-4 rounded-md bg-white border border-gray-300 text-gray-700 text-sm font-medium hover:bg-gray-50 flex items-center gap-1.5"
        >
          <svg className="w-4 h-4 text-blue-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
          </svg>
          Share
        </button>
      )}
      {page.isOwner && (
        <button
          onClick={handleDelete}
          className="h-9 w-9 rounded-md text-gray-600 hover:bg-gray-100 hover:text-gray-900 flex items-center justify-center"
          title="Delete"
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
          </svg>
        </button>
      )}
      <div className="relative">
        <button
          onClick={() => setShowMoreMenu(!showMoreMenu)}
          className="h-9 w-9 rounded-md text-gray-600 hover:bg-gray-100 flex items-center justify-center"
        >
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

  if (loading) {
    return (
      <ConfluenceLayout>
        <div className="p-8 flex items-center justify-center">Loading page...</div>
      </ConfluenceLayout>
    );
  }



const handleAskAccess = async (role) => {
  try {

await fetch(
            `${API_BASE}/pages/${pageId}/request-access`,
            {

  method: "POST",
  headers: {
    "Content-Type": "application/json",
    Authorization: `Bearer ${localStorage.getItem("accessToken")}`,

  },
  body: JSON.stringify({ role }),
});


    setShowAccessMenu(false);
    alert(`Access request (${role}) sent to page owner`);
  } catch (error) {
    console.error(error);
    alert("Failed to send access request. Please try again.");
  }
};




  if (!page) {
    return (
      <ConfluenceLayout>
        <div className="p-8">
          {loading ? null : (
            <>
              <p className="text-gray-600 mb-4">
                Page not found or you do not have access to this page.
              </p>
              <div className="relative inline-block">
                <button
                  onClick={() => setShowAccessMenu((p) => !p)}
                  className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700"
                >
                  Ask Access
                </button>

                {showAccessMenu && (
                  <div className="absolute mt-2 w-44 bg-white border border-gray-200 rounded shadow z-50">

<button
  onClick={() => handleAskAccess('VIEW')}
  className="w-full px-4 py-2 text-left text-sm hover:bg-gray-100"
>
  Request view access
</button>
<button
  onClick={() => handleAskAccess('EDIT')}
  className="w-full px-4 py-2 text-left text-sm hover:bg-gray-100"
>
  Request edit access
</button>




                  </div>
                )}
              </div>



            </>
          )}
        </div>
      </ConfluenceLayout>
    );
  }


  const updatedAt = (page.lastEditedAt ? new Date(page.lastEditedAt) : page.updatedAt ? new Date(page.updatedAt) : null);
  const updatedAtStr = updatedAt ? updatedAt.toLocaleString() : 'Edited just now';

  return (
    <ConfluenceLayout
      headerRight={headerRight}
      showPageHeader
      pageTitle={title}
      pageUpdatedAt={updatedAtStr}
      pageAuthor={user?.username}
      prependCreateLink
      createHref={page?.spaceId ? `/spaces/${page.spaceId}` : '/spaces'}
    >
      <div className="max-w-4xl mx-auto px-6 py-8">
        <h1 className="text-3xl font-bold text-gray-900 mb-2 border-0 outline-none focus:ring-0 bg-transparent w-full" style={{ minHeight: '2.5rem' }}>

<input
  type="text"
  value={title}
  disabled={!page.canEdit}
  onChange={(e) => handleTitleChange(e.target.value)}
  placeholder="Page title"
  className={`w-full text-3xl font-bold text-gray-900 border-0 outline-none focus:ring-0 bg-transparent p-0
    ${!page.canEdit ? 'cursor-not-allowed opacity-70' : ''}
  `}
/>

        </h1>
        <div className="flex items-center gap-2 text-sm text-gray-500 mb-8">
          <div className="w-6 h-6 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-xs font-semibold">
            {(user?.username || 'U').charAt(0).toUpperCase()}
          </div>
          <span>By {page.ownerName || user?.username || 'Unknown'} • Add a reaction</span>
          {(page.lastEditedByName || page.lastEditedAt) && (
            <span className="text-gray-400">
              • Last edited by {page.lastEditedByName || page.updatedByName} at {page.lastEditedAt ? new Date(page.lastEditedAt).toLocaleString() : (page.updatedAt ? new Date(page.updatedAt).toLocaleString() : '')}
            </span>
          )}

{!page.canEdit && (
  <div className="ml-2 flex items-center gap-2">
    <span className="px-2 py-0.5 text-xs rounded bg-gray-200 text-gray-700">
      View only
    </span>

    {!page.isOwner && (
      <button
        onClick={() => handleAskAccess("EDIT")}
        className="px-2 py-0.5 text-xs rounded bg-yellow-500 text-white hover:bg-yellow-600"
      >
        Request Edit Access
      </button>
    )}
  </div>
)}

  <div className="mt-2 flex items-center gap-4 text-sm text-gray-500">

<span> {activeUsers.length + 1} users viewing</span>
<div className="flex items-center gap-2">
  {activeUsers.map(user => (
    <div
      key={user.userId}
      className="w-7 h-7 rounded-full bg-blue-100 text-blue-700 flex items-center justify-center text-xs font-semibold"
      title={user.username}
    >
      {user.username.charAt(0).toUpperCase()}
    </div>
  ))}
</div>




{typingUsers.length > 0 && (
  <span className="text-blue-600 animate-pulse">
    {typingUsers.join(", ")} {typingUsers.length === 1 ? "is" : "are"} typing...
  </span>
)}

  </div>


        </div>

        <TipTapEditor
          content={content ? JSON.parse(content) : null}
          onChange={handleContentChange}
          editable={Boolean(page.canEdit)}
        />
        {page.isOwner && accessRequests.length > 0 && (
          <div className="mt-6 border rounded-lg p-4 bg-yellow-50">
            <h3 className="font-semibold mb-3">Access Requests</h3>

            {accessRequests.map((r) => (
              <div
                key={r.id}
                className="flex justify-between items-center mb-2 text-sm"
              >
                <span>
                  {r.requestedByName} requested <b>{r.requestedRole}</b> access
                </span>

                <div className="flex gap-2">



<button
  disabled={processingRequestId === r.id}
  onClick={async () => {
    setProcessingRequestId(r.id);
//     await approveAccess(r.id);
await approveAccess(r.id, r.requestedRole);

    setProcessingRequestId(null);
  }}
  className="px-3 py-1 text-green-700 bg-green-100 rounded disabled:opacity-50"
>
  Approve
</button>

<button
  disabled={processingRequestId === r.id}
  onClick={async () => {
    setProcessingRequestId(r.id);
    await rejectAccess(r.id);
    setProcessingRequestId(null);
  }}
  className="px-3 py-1 text-red-700 bg-red-100 rounded disabled:opacity-50"
>
  Reject
</button>


                </div>
              </div>
            ))}
          </div>
        )}


        {/* Content block buttons (Table, Info panel, etc.) */}
        <div className="mt-8 flex flex-wrap gap-2">
          <button
            onClick={() => {}}
            className="px-4 py-2 rounded-lg border border-gray-200 text-sm text-gray-600 hover:bg-gray-50 flex items-center gap-2"
          >
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 10h16M4 14h16M4 18h16" /></svg>
            Table
          </button>
          <button className="px-4 py-2 rounded-lg border border-gray-200 text-sm text-gray-600 hover:bg-gray-50 flex items-center gap-2">
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
            Info panel
          </button>
          <button className="px-4 py-2 rounded-lg border border-gray-200 text-sm text-gray-600 hover:bg-gray-50 flex items-center gap-2">
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" /></svg>
            Table of contents
          </button>
          <button className="px-4 py-2 rounded-lg border border-gray-200 text-sm text-gray-600 hover:bg-gray-50 flex items-center gap-2">
            More elements
          </button>
        </div>

        {/* Comments & Versions panels */}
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
                <textarea className="w-full p-2 border rounded mb-2 text-sm" rows={3} placeholder="Add a comment..." value={newComment.content} onChange={(e) => setNewComment({ ...newComment, content: e.target.value })} />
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

      {/* Share modal */}
      {showShareModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl p-6 max-w-md w-full">
            <h3 className="text-lg font-semibold mb-4">Share</h3>
            <p className="text-sm text-gray-600 mb-4">Anyone with the link can view this page.</p>
            <div className="flex gap-2">
              <input type="text" readOnly value={typeof window !== 'undefined' ? window.location.href : ''} className="flex-1 px-3 py-2 border rounded text-sm" />
              <button onClick={handleCopyLink} className="px-4 py-2 bg-blue-600 text-white rounded text-sm hover:bg-blue-700">Copy link</button>
            </div>
            <button onClick={() => setShowShareModal(false)} className="mt-4 w-full py-2 border rounded text-sm hover:bg-gray-50">Close</button>
          </div>
        </div>
      )}
    </ConfluenceLayout>
  );
}

export default PageEditor;
