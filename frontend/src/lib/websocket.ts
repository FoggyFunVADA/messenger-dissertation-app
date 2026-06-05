import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { Message } from './api';

const WS_URL = import.meta.env.VITE_WS_URL || '/ws';

let client: Client | null = null;
const connectHandlers = new Set<(stompClient: Client) => void>();

export function connectWebSocket(
  token: string,
  onMessage: (chatId: string, message: Message) => void,
  onNotification?: (data: unknown) => void
): Client {
  if (client?.active) {
    return client;
  }

  client = new Client({
    webSocketFactory: () => new SockJS(WS_URL) as WebSocket,
    connectHeaders: { Authorization: `Bearer ${token}` },
    reconnectDelay: 3000,
    onConnect: () => {
      console.log('WebSocket connected');
      connectHandlers.forEach((handler) => handler(client!));
    },
    onStompError: (frame) => {
      console.error('STOMP error', frame);
    },
  });

  client.activate();
  return client;
}

export function onWebSocketConnected(handler: (stompClient: Client) => void) {
  connectHandlers.add(handler);
  if (client?.connected) {
    handler(client);
  }
  return () => connectHandlers.delete(handler);
}

export function subscribeToChat(stompClient: Client, chatId: string, callback: (msg: Message) => void) {
  return stompClient.subscribe(`/topic/chat/${chatId}`, (frame) => {
    const message = JSON.parse(frame.body) as Message;
    callback(message);
  });
}

export function subscribeToNotifications(stompClient: Client, callback: (data: unknown) => void) {
  return stompClient.subscribe('/user/queue/notifications', (frame) => {
    callback(JSON.parse(frame.body));
  });
}

export function sendChatMessage(stompClient: Client, chatId: string, content: string) {
  stompClient.publish({
    destination: `/app/chat/${chatId}/send`,
    body: JSON.stringify({ chatId, content, type: 'TEXT' }),
  });
}

export function disconnectWebSocket() {
  if (client) {
    client.deactivate();
    client = null;
    connectHandlers.clear();
  }
}

export function getStompClient(): Client | null {
  return client;
}
