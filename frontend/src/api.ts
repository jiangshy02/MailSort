import type { Account, Email, PageResponse, CategoryStats } from './types';

const BASE = '/api';

async function get<T>(url: string): Promise<T> {
  const res = await fetch(BASE + url);
  if (!res.ok) throw new Error(`${res.status}`);
  return res.json();
}

async function post<T>(url: string, body?: unknown): Promise<T> {
  const res = await fetch(BASE + url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) throw new Error(`${res.status}`);
  return res.json();
}

async function put<T>(url: string, body?: unknown): Promise<T> {
  const res = await fetch(BASE + url, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) throw new Error(`${res.status}`);
  return res.json();
}

async function del(url: string): Promise<void> {
  await fetch(BASE + url, { method: 'DELETE' });
}

// Accounts
export const listAccounts = () => get<Account[]>('/accounts');
export const createAccount = (data: {
  email: string; imapHost: string; imapPort: number;
  smtpHost: string; smtpPort: number; username: string; password: string;
}) => post<Account>('/accounts', data);
export const updateAccount = (id: number, data: {
  email: string; imapHost: string; imapPort: number;
  smtpHost: string; smtpPort: number; username: string; password?: string;
}) => put<Account>(`/accounts/${id}`, data);
export const deleteAccount = (id: number) => del(`/accounts/${id}`);
export const syncAccount = (id: number) => post<{ synced: number }>(`/accounts/${id}/sync`);

// Emails
export const listEmails = (params: {
  page?: number; size?: number; category?: string; accountId?: number; q?: string;
} = {}) => {
  const sp = new URLSearchParams();
  if (params.page !== undefined) sp.set('page', String(params.page));
  if (params.size !== undefined) sp.set('size', String(params.size));
  if (params.category) sp.set('category', params.category);
  if (params.accountId) sp.set('accountId', String(params.accountId));
  if (params.q) sp.set('q', params.q);
  return get<PageResponse<Email>>(`/emails?${sp}`);
};

export const getEmail = (id: number) => get<Email>(`/emails/${id}`);
export const markRead = (id: number) => post<{ ok: boolean }>(`/emails/${id}/mark-read`);
export const deleteEmail = (id: number) => del(`/emails/${id}`);
export const updateCategory = (id: number, category: string) =>
  put<{ ok: boolean }>(`/emails/${id}/category`, { category });
export const reclassify = (id: number) => post<{ category: string }>(`/emails/${id}/reclassify`);
export const getCategories = () => get<{ categories: string[] }>('/emails/categories');
export const getStats = () => get<CategoryStats>('/emails/stats');
