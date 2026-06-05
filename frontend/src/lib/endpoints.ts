export const endpoints = {
  auth: {
    register: '/api/auth/register',
    login: '/api/auth/login',
    me: '/api/auth/me',
  },
  chats: {
    list: '/api/chats',
    byId: (chatId: string) => `/api/chats/${chatId}`,
    direct: (userId: string) => `/api/chats/direct/${userId}`,
    group: '/api/chats/group',
    messages: (chatId: string) => `/api/chats/${chatId}/messages`,
    read: (chatId: string) => `/api/chats/${chatId}/read`,
  },
  messages: {
    byId: (messageId: string) => `/api/messages/${messageId}`,
    read: (messageId: string) => `/api/messages/${messageId}/read`,
    forward: (messageId: string) => `/api/messages/${messageId}/forward`,
  },
  files: {
    upload: '/api/files/upload',
    byId: (fileId: string) => `/api/files/${fileId}`,
  },
  users: {
    search: '/api/users/search',
    me: '/api/users/me',
    avatar: '/api/users/me/avatar',
  },
  contacts: {
    list: '/api/contacts',
    incoming: '/api/contacts/incoming',
    outgoing: '/api/contacts/outgoing',
    request: (userId: string) => `/api/contacts/request/${userId}`,
    accept: (contactId: string) => `/api/contacts/accept/${contactId}`,
    byId: (contactId: string) => `/api/contacts/${contactId}`,
  },
  search: {
    default: '/api/search',
    mongo: '/api/search/mongo',
    elastic: '/api/search/elastic',
    compare: '/api/search/compare',
  },
  benchmarks: {
    list: '/api/benchmarks',
    summary: '/api/benchmarks/summary',
    seed: '/api/benchmarks/seed',
    exportCsv: '/api/benchmarks/export.csv',
  },
  adminUsers: {
    list: '/api/users/admin',
    byId: (userId: string) => `/api/users/admin/${userId}`,
    block: (userId: string) => `/api/users/admin/${userId}/block`,
    unblock: (userId: string) => `/api/users/admin/${userId}/unblock`,
  },
  ai: {
    chat: '/api/ai/chat',
    status: '/api/ai/status',
  },
  notifications: {
    list: '/api/notifications',
    unreadCount: '/api/notifications/unread-count',
    byId: (notificationId: string) => `/api/notifications/${notificationId}`,
    read: (notificationId: string) => `/api/notifications/${notificationId}/read`,
    readAll: '/api/notifications/read-all',
  },
};
