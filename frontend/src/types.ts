export interface Account {
  id: number;
  email: string;
  imapHost: string;
  imapPort: number;
  smtpHost: string;
  smtpPort: number;
  username: string;
  encryptedPassword: string;
  enabled: boolean;
  lastSyncAt: string;
  syncError: string | null;
}

export interface Email {
  id: number;
  accountId: number;
  messageId: string;
  fromAddr: string;
  toAddr: string;
  subject: string;
  bodyText: string;
  bodyHtml: string;
  receivedAt: string;
  isRead: boolean;
  isDeleted: boolean;
  category: string;
  categorySource: string;
}

export interface PageResponse<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
}

export interface CategoryStats {
  [key: string]: number;
}
