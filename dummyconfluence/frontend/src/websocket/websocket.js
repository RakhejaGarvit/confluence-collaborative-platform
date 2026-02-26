import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

let stompClient = null;

export const connectWebSocket = (topic, onMessage, onError) => {

  if (stompClient) {
    stompClient.deactivate();
    stompClient = null;
  }

  const socket = new SockJS('http://localhost:8080/ws');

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

      const user = JSON.parse(localStorage.getItem("user"));
      if (user && topic?.includes("/topic/page/")) {

        const pageId = topic.split("/").pop();

        // Subscribe to viewer updates
        stompClient.subscribe(
          `/topic/page/${pageId}/viewers`,
          (message) => {
            const viewers = JSON.parse(message.body);
            console.log("Current viewers:", viewers);


            if (onMessage) {
              onMessage({ type: "VIEWERS", viewers });
            }
          }
        );
      }


      if (topic) {
        stompClient.subscribe(topic, (message) => {
          const update = JSON.parse(message.body);
          if (onMessage) onMessage(update);
        });
      }

      if (user && topic?.includes("/topic/page/")) {
        const pageId = topic.split("/").pop();

        stompClient.publish({
          destination: "/app/page.update",
          body: JSON.stringify({
            pageId: parseInt(pageId),
            userId: user.id,
            username: user.username,
            type: "JOIN"
          })
        });
      }

      if (user?.id) {
        stompClient.subscribe(`/topic/notifications/${user.id}`, () => {
          if (onMessage) onMessage({ type: "NOTIFICATION" });
        });
      }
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
  return stompClient;
};

export const disconnectWebSocket = () => {
  if (stompClient) {
    stompClient.deactivate();
    stompClient = null;
  }
};




export const sendPageUpdate = (
  pageId,
  content,
  title,
  userId,
  username,
  type = 'content'
) => {
  if (stompClient && stompClient.connected) {
    stompClient.publish({
      destination: `/app/page.update`,
      body: JSON.stringify({
        pageId,
        content,
        title,
        userId,
        username,
        type,
      }),
    });
  }
};
