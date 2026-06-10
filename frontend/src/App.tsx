import { useEffect, useState, useCallback } from 'react';
import {
  Inbox, AlertTriangle, Briefcase, Code, CreditCard,
  MessageSquare, BookOpen, Tag, Bell, Reply, RefreshCw,
  Trash2, CheckCircle2, Settings, Plus, X, Mail,
  Search, Loader2
} from 'lucide-react';
import type { Account, Email, CategoryStats } from './types';
import * as api from './api';

const CAT_ICONS: Record<string, React.ReactNode> = {
  '重要/安全': <AlertTriangle size={16} />,
  '工作/会议': <Briefcase size={16} />,
  '工作/开发': <Code size={16} />,
  '账单/财务': <CreditCard size={16} />,
  '社交/社区': <MessageSquare size={16} />,
  '订阅/周报': <BookOpen size={16} />,
  '促销/营销': <Tag size={16} />,
  '通知/系统': <Bell size={16} />,
  '待回复': <Reply size={16} />,
  '未分类': <Inbox size={16} />,
};

const CAT_COLORS: Record<string, string> = {
  '重要/安全': 'text-red-600 bg-red-50',
  '工作/会议': 'text-blue-600 bg-blue-50',
  '工作/开发': 'text-indigo-600 bg-indigo-50',
  '账单/财务': 'text-amber-600 bg-amber-50',
  '社交/社区': 'text-green-600 bg-green-50',
  '订阅/周报': 'text-purple-600 bg-purple-50',
  '促销/营销': 'text-pink-600 bg-pink-50',
  '通知/系统': 'text-gray-500 bg-gray-100',
  '待回复': 'text-orange-600 bg-orange-50',
  '未分类': 'text-gray-400 bg-gray-50',
};

export default function App() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [emails, setEmails] = useState<Email[]>([]);
  const [selectedEmail, setSelectedEmail] = useState<Email | null>(null);
  const [selectedCat, setSelectedCat] = useState('全部');
  const [stats, setStats] = useState<CategoryStats>({});
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [searchQ, setSearchQ] = useState('');
  const [loading, setLoading] = useState(false);
  const [showAccounts, setShowAccounts] = useState(false);
  const [syncing, setSyncing] = useState<number | null>(null);

  const loadEmails = useCallback(async () => {
    setLoading(true);
    try {
      const cat = selectedCat === '全部' ? undefined : selectedCat;
      const res = await api.listEmails({ page, size: 20, category: cat, q: searchQ || undefined });
      setEmails(res.content);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch { setEmails([]); }
    setLoading(false);
  }, [selectedCat, page, searchQ]);

  const loadStats = useCallback(async () => {
    try { setStats(await api.getStats()); } catch { /* ignore */ }
  }, []);

  const loadAccounts = useCallback(async () => {
    try { setAccounts(await api.listAccounts()); } catch { /* ignore */ }
  }, []);

  useEffect(() => { loadEmails(); }, [loadEmails]);
  useEffect(() => { loadStats(); loadAccounts(); }, [loadStats, loadAccounts]);

  const handleSelect = async (email: Email) => {
    setSelectedEmail(email);
    if (!email.isRead) {
      try {
        await api.markRead(email.id);
        setEmails(prev => prev.map(e => e.id === email.id ? { ...e, isRead: true } : e));
        loadStats();
      } catch { /* ignore */ }
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await api.deleteEmail(id);
      if (selectedEmail?.id === id) setSelectedEmail(null);
      loadEmails(); loadStats();
    } catch { /* ignore */ }
  };

  const handleCategoryChange = async (id: number, cat: string) => {
    try {
      await api.updateCategory(id, cat);
      if (selectedEmail?.id === id) setSelectedEmail(prev => prev ? { ...prev, category: cat } : null);
      loadEmails(); loadStats();
    } catch { /* ignore */ }
  };

  const handleSync = async (id: number) => {
    setSyncing(id);
    try { await api.syncAccount(id); } catch { /* ignore */ }
    setSyncing(null);
    loadEmails(); loadStats();
  };

  const totalCount = Object.values(stats).reduce((a, b) => (a || 0) + (b || 0), 0) || 0;

  const categories = ['全部', '重要/安全', '工作/会议', '工作/开发', '账单/财务', '社交/社区', '订阅/周报', '促销/营销', '通知/系统', '待回复', '未分类'];

  return (
    <div className="flex h-screen bg-gray-50 text-gray-900">
      {/* Sidebar */}
      <aside className="w-56 bg-white border-r border-gray-200 flex flex-col shrink-0">
        <div className="p-4 border-b border-gray-100">
          <h1 className="text-lg font-bold flex items-center gap-2 text-indigo-600">
            <Mail size={20} /> MailSort
          </h1>
          <p className="text-xs text-gray-400 mt-1">{totalCount} 封邮件</p>
          {accounts.map(a => (
            <div key={a.id} className="flex items-center gap-2 mt-2 text-xs text-gray-500">
              <span className={`w-2 h-2 rounded-full ${a.syncError ? 'bg-red-400' : 'bg-green-400'}`} />
              <span className="truncate">{a.email}</span>
              <button onClick={() => handleSync(a.id)} disabled={syncing === a.id} className="ml-auto p-0.5 hover:bg-gray-100 rounded">
                {syncing === a.id ? <Loader2 size={12} className="animate-spin" /> : <RefreshCw size={12} />}
              </button>
            </div>
          ))}
        </div>

        <nav className="flex-1 overflow-y-auto py-2">
          {categories.map(cat => {
            const count = cat === '全部' ? totalCount : (stats[cat] || 0);
            return (
              <button
                key={cat}
                onClick={() => { setSelectedCat(cat); setPage(0); setSelectedEmail(null); }}
                className={`w-full flex items-center gap-2 px-4 py-2 text-sm transition-colors
                  ${selectedCat === cat ? 'bg-indigo-50 text-indigo-700 font-medium border-r-2 border-indigo-500' : 'text-gray-600 hover:bg-gray-50'}`}
              >
                <span className={CAT_COLORS[cat] || 'text-gray-400'}>{CAT_ICONS[cat] || <Inbox size={16} />}</span>
                <span className="flex-1 text-left truncate">{cat}</span>
                {count > 0 && <span className="text-xs text-gray-400 tabular-nums">{count}</span>}
              </button>
            );
          })}
        </nav>

        <div className="p-3 border-t border-gray-100">
          <button
            onClick={() => setShowAccounts(true)}
            className="w-full flex items-center gap-2 px-3 py-2 text-sm text-gray-500 hover:bg-gray-100 rounded-lg transition-colors"
          >
            <Settings size={14} /> 管理账户
          </button>
        </div>
      </aside>

      {/* Email List */}
      <main className="flex-1 flex flex-col min-w-0">
        <header className="px-4 py-3 border-b border-gray-200 bg-white flex items-center gap-3">
          <h2 className="text-sm font-semibold text-gray-700">{selectedCat}</h2>
          <div className="flex-1" />
          <div className="relative">
            <Search size={14} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400" />
            <input
              type="text" placeholder="搜索邮件..."
              value={searchQ}
              onChange={e => { setSearchQ(e.target.value); setPage(0); }}
              className="pl-8 pr-3 py-1.5 text-sm border border-gray-200 rounded-lg w-56 focus:outline-none focus:border-indigo-300"
            />
          </div>
          <span className="text-xs text-gray-400">
            {totalElements > 0 ? `${page * 20 + 1}-${Math.min((page + 1) * 20, totalElements)} / ${totalElements}` : ''}
          </span>
        </header>

        <div className="flex-1 overflow-y-auto">
          {loading ? (
            <div className="flex items-center justify-center h-32 text-gray-400">
              <Loader2 size={24} className="animate-spin" />
            </div>
          ) : emails.length === 0 ? (
            <div className="flex flex-col items-center justify-center h-64 text-gray-400">
              <Inbox size={48} className="mb-3 opacity-30" />
              <p className="text-sm">暂无邮件</p>
              <p className="text-xs mt-1">添加邮箱账户后自动同步</p>
            </div>
          ) : (
            <>
              {emails.map(email => (
                <button
                  key={email.id}
                  onClick={() => handleSelect(email)}
                  className={`w-full text-left px-4 py-3 border-b border-gray-100 hover:bg-gray-50 transition-colors
                    ${selectedEmail?.id === email.id ? 'bg-indigo-50 border-l-2 border-l-indigo-500' : ''}
                    ${!email.isRead ? 'font-semibold' : ''}`}
                >
                  <div className="flex items-start gap-3">
                    <span className="text-xs text-gray-400 mt-0.5 shrink-0 w-12 text-right tabular-nums">
                      {formatTime(email.receivedAt)}
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        <span className="text-sm truncate text-gray-800">{email.subject || '(无主题)'}</span>
                        <span className={`text-[10px] px-1.5 py-0.5 rounded-full shrink-0 ${CAT_COLORS[email.category] || 'text-gray-400 bg-gray-50'}`}>
                          {email.category}
                        </span>
                      </div>
                      <div className="flex items-center gap-2 mt-0.5">
                        <span className="text-xs text-gray-400 truncate">{email.fromAddr}</span>
                        {!email.isRead && <span className="w-2 h-2 rounded-full bg-indigo-500 shrink-0" />}
                      </div>
                      <p className="text-xs text-gray-500 truncate mt-0.5">{email.bodyText?.slice(0, 80) || ''}</p>
                    </div>
                  </div>
                </button>
              ))}
              {totalPages > 1 && (
                <div className="flex items-center justify-center gap-2 py-3">
                  <button onClick={() => setPage(p => Math.max(0, p - 1))} disabled={page === 0}
                    className="px-3 py-1 text-sm border rounded disabled:opacity-30">上一页</button>
                  <span className="text-sm text-gray-500">{page + 1} / {totalPages}</span>
                  <button onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))} disabled={page >= totalPages - 1}
                    className="px-3 py-1 text-sm border rounded disabled:opacity-30">下一页</button>
                </div>
              )}
            </>
          )}
        </div>
      </main>

      {/* Detail Panel */}
      {selectedEmail && (
        <aside className="w-96 bg-white border-l border-gray-200 flex flex-col shrink-0 overflow-y-auto">
          <div className="p-4 border-b border-gray-100 flex items-center justify-between">
            <h3 className="text-sm font-semibold truncate">{selectedEmail.subject || '(无主题)'}</h3>
            <button onClick={() => setSelectedEmail(null)} className="p-1 hover:bg-gray-100 rounded">
              <X size={16} className="text-gray-400" />
            </button>
          </div>

          <div className="p-4 border-b border-gray-100 space-y-2 text-sm">
            <div><span className="text-gray-400">发件人：</span>{selectedEmail.fromAddr}</div>
            <div><span className="text-gray-400">收件人：</span>{selectedEmail.toAddr}</div>
            <div><span className="text-gray-400">时间：</span>{formatFullTime(selectedEmail.receivedAt)}</div>
            <div className="flex items-center gap-2">
              <span className="text-gray-400">分类：</span>
              <select
                value={selectedEmail.category}
                onChange={e => handleCategoryChange(selectedEmail.id, e.target.value)}
                className="text-xs border rounded px-2 py-0.5"
              >
                {categories.filter(c => c !== '全部').map(c => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
              <span className="text-[10px] text-gray-400">{selectedEmail.categorySource}</span>
            </div>
          </div>

          <div className="flex-1 p-4 overflow-y-auto">
            {selectedEmail.bodyHtml ? (
              <div className="text-sm prose prose-sm max-w-none" dangerouslySetInnerHTML={{ __html: selectedEmail.bodyHtml }} />
            ) : (
              <pre className="text-sm whitespace-pre-wrap font-sans text-gray-700">{selectedEmail.bodyText}</pre>
            )}
          </div>

          <div className="p-3 border-t border-gray-100 flex gap-2">
            <button
              onClick={() => handleDelete(selectedEmail.id)}
              className="flex items-center gap-1 px-3 py-1.5 text-sm text-red-600 hover:bg-red-50 rounded-lg transition-colors"
            >
              <Trash2 size={14} /> 删除
            </button>
            <div className="flex-1" />
            {!selectedEmail.isRead && (
              <button
                onClick={async () => { await api.markRead(selectedEmail.id); setSelectedEmail(prev => prev ? { ...prev, isRead: true } : null); loadEmails(); loadStats(); }}
                className="flex items-center gap-1 px-3 py-1.5 text-sm text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
              >
                <CheckCircle2 size={14} /> 标为已读
              </button>
            )}
          </div>
        </aside>
      )}

      {/* Account Manager Modal */}
      {showAccounts && <AccountManager accounts={accounts} onClose={() => { setShowAccounts(false); loadAccounts(); loadStats(); loadEmails(); }} />}
    </div>
  );
}

function AccountManager({ accounts, onClose }: { accounts: Account[]; onClose: () => void }) {
  const [adding, setAdding] = useState(false);
  const [form, setForm] = useState({ email: '', imapHost: '', imapPort: 993, smtpHost: '', smtpPort: 465, username: '', password: '' });
  const [error, setError] = useState('');

  const handleAdd = async () => {
    setError('');
    try {
      await api.createAccount(form);
      setAdding(false);
      onClose();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : '添加失败');
    }
  };

  const handleDelete = async (id: number) => {
    await api.deleteAccount(id);
    onClose();
  };

  return (
    <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50" onClick={onClose}>
      <div className="bg-white rounded-xl shadow-xl w-full max-w-md p-6" onClick={e => e.stopPropagation()}>
        <div className="flex items-center justify-between mb-4">
          <h3 className="font-semibold text-lg">邮箱账户</h3>
          <button onClick={onClose}><X size={20} className="text-gray-400" /></button>
        </div>

        {accounts.map(a => (
          <div key={a.id} className="flex items-center gap-3 py-2 border-b border-gray-100">
            <span className={`w-2 h-2 rounded-full ${a.syncError ? 'bg-red-400' : 'bg-green-400'}`} />
            <div className="flex-1 min-w-0">
              <p className="text-sm font-medium truncate">{a.email}</p>
              <p className="text-xs text-gray-400">{a.lastSyncAt ? `上次同步: ${formatFullTime(a.lastSyncAt)}` : '未同步'}</p>
              {a.syncError && <p className="text-xs text-red-500 truncate">{a.syncError}</p>}
            </div>
            <button onClick={() => handleDelete(a.id)} className="p-1 text-red-400 hover:bg-red-50 rounded">
              <Trash2 size={14} />
            </button>
          </div>
        ))}

        {!adding ? (
          <button onClick={() => setAdding(true)} className="mt-3 flex items-center gap-1 text-sm text-indigo-600 hover:bg-indigo-50 px-2 py-1 rounded">
            <Plus size={14} /> 添加账户
          </button>
        ) : (
          <div className="mt-3 space-y-2">
            {['email','username','password','imapHost','smtpHost'].map(f => (
              <input key={f}
                type={f === 'password' ? 'password' : 'text'}
                placeholder={{email:'邮箱地址',username:'用户名',password:'密码',imapHost:'IMAP服务器',smtpHost:'SMTP服务器'}[f]}
                className="w-full px-3 py-1.5 text-sm border border-gray-200 rounded-lg focus:outline-none focus:border-indigo-300"
                value={(form as Record<string, unknown>)[f] as string}
                onChange={e => setForm(prev => ({ ...prev, [f]: e.target.value }))}
              />
            ))}
            {error && <p className="text-xs text-red-500">{error}</p>}
            <div className="flex gap-2">
              <button onClick={handleAdd} className="px-4 py-1.5 bg-indigo-600 text-white text-sm rounded-lg hover:bg-indigo-700">保存</button>
              <button onClick={() => setAdding(false)} className="px-4 py-1.5 text-sm text-gray-500 hover:bg-gray-100 rounded-lg">取消</button>
            </div>
          </div>
        )}

        <div className="mt-4 p-3 bg-gray-50 rounded-lg text-xs text-gray-500">
          <p className="font-medium mb-1 text-gray-600">常用邮箱配置</p>
          <div className="grid grid-cols-2 gap-1">
            <span>QQ: imap.qq.com / smtp.qq.com</span>
            <span>163: imap.163.com / smtp.163.com</span>
            <span>Outlook: outlook.office365.com</span>
            <span>阿里企业邮: imap.aliyun.com</span>
            <span>Gmail: imap.gmail.com</span>
          </div>
        </div>
      </div>
    </div>
  );
}

function formatTime(ts: string): string {
  if (!ts) return '';
  const d = new Date(ts);
  const now = new Date();
  if (d.toDateString() === now.toDateString()) {
    return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  }
  return d.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' });
}

function formatFullTime(ts: string): string {
  if (!ts) return '';
  const d = new Date(ts);
  return d.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' });
}
