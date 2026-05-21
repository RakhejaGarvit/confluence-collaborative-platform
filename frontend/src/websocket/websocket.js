import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

let stompClient = null;
const activeSubscriptions = new Map(); // topic -> { callbacks: Set, subscription: obj, viewersSubscription: obj }

export const connectWebSocket = (topic, onMessage, onError) => {
  const user = JSON.parse(localStorage.getItem('user'));
  if (!user) return null;

  const userId = user.id || user.userId;
  const resolvedTopic = topic || `/topic/notifications/${userId}`;

  if (!activeSubscriptions.has(resolvedTopic)) {
    activeSubscriptions.set(resolvedTopic, {
      callbacks: new Set(),
      subscription: null,
      viewersSubscription: null
    });
  }

  const subData = activeSubscriptions.get(resolvedTopic);
  if (onMessage) {
    subData.callbacks.add(onMessage);
  }

  if (!stompClient) {
    const socket = new SockJS(import.meta.env.VITE_WS_URL || 'http://localhost:8080/ws');
    stompClient = new Client({
      webSocketFactory: () => socket,
      connectHeaders: {
        Authorization: `Bearer ${localStorage.getItem('accessToken')}`,
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        console.log('WebSocket connected');
        activeSubscriptions.forEach((data, top) => {
          subscribeToTopic(top, data);
        });
      },
      onStompError: (frame) => {
        console.error('STOMP error:', frame);
        if (onError) onError(frame);
      },
      onWebSocketClose: () => {
        console.log('WebSocket closed');
      },
    });
    stompClient.activate();
  } else if (stompClient.connected) {
    subscribeToTopic(resolvedTopic, subData);
  }

  return stompClient;
};

const subscribeToTopic = (topic, subData) => {
  const user = JSON.parse(localStorage.getItem('user'));
  if (!stompClient || !stompClient.connected) return;

  // Only subscribe Stomp if not already subscribed
  if (subData.subscription) {
    return;
  }

  subData.subscription = stompClient.subscribe(topic, (message) => {
    let update;
    try {
      update = JSON.parse(message.body);
    } catch (e) {
      update = message.body;
    }
    // Fire all callbacks registered for this topic
    subData.callbacks.forEach((cb) => {
      try {
        cb(update);
      } catch (err) {
        console.error('Error in callback:', err);
      }
    });
  });

  if (topic.startsWith('/topic/document/')) {
    const documentId = topic.split('/').pop();

    subData.viewersSubscription = stompClient.subscribe(`/topic/document/${documentId}/viewers`, (message) => {
      try {
        const viewers = JSON.parse(message.body);
        const update = { type: 'VIEWERS', viewers };
        subData.callbacks.forEach((cb) => {
          try {
            cb(update);
          } catch (err) {
            console.error('Error in callback:', err);
          }
        });
      } catch (e) {
        console.error('Failed to parse viewers list', e);
      }
    });

    stompClient.publish({
      destination: '/app/document.update',
      body: JSON.stringify({
        documentId: parseInt(documentId),
        userId: user.id || user.userId,
        username: user.username,
        type: 'JOIN',
      }),
    });
  }
};

export const disconnectWebSocket = (topic, callback) => {
  const user = JSON.parse(localStorage.getItem('user'));
  const userId = user ? (user.id || user.userId) : null;
  const resolvedTopic = topic || (userId ? `/topic/notifications/${userId}` : null);

  if (resolvedTopic && activeSubscriptions.has(resolvedTopic)) {
    const subData = activeSubscriptions.get(resolvedTopic);
    if (callback) {
      subData.callbacks.delete(callback);
    }

    // If no callbacks are left, or if callback was not specified, clean up the topic subscription
    if (subData.callbacks.size === 0 || !callback) {
      if (subData.subscription) subData.subscription.unsubscribe();
      if (subData.viewersSubscription) subData.viewersSubscription.unsubscribe();
      activeSubscriptions.delete(resolvedTopic);
      console.log(`Unsubscribed from topic: ${resolvedTopic}`);
    }
  }

  if (activeSubscriptions.size === 0) {
    if (stompClient) {
      stompClient.deactivate();
      stompClient = null;
      console.log('WebSocket client deactivated');
    }
    activeSubscriptions.clear();
  }
};

export const sendDocumentUpdate = (documentId, content, title, userId, username, type = 'content') => {
  if (stompClient && stompClient.connected) {
    stompClient.publish({
      destination: '/app/document.update',
      body: JSON.stringify({ documentId, content, title, userId, username, type }),
    });
  }
};
