import { useEffect, useRef, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { aiApi } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Bot, Info, Trash2 } from 'lucide-react';
import { useAuthStore } from '@/store/authStore';

interface Message {
  role: 'user' | 'assistant';
  content: string;
  provider?: string;
  durationMs?: number;
}

const STORAGE_KEY = 'messenger.ai.messages';

export default function AIPage() {
  const [messages, setMessages] = useState<Message[]>(() => {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]') as Message[];
    } catch {
      return [];
    }
  });
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement | null>(null);
  const role = useAuthStore((s) => s.role);
  const isAdmin = role === 'ADMIN';
  const { data: status } = useQuery({
    queryKey: ['ai', 'status'],
    queryFn: () => aiApi.status().then((r) => r.data),
    enabled: isAdmin,
  });

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(messages));
  }, [messages]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const handleSend = async () => {
    if (!input.trim()) return;
    const userMsg: Message = { role: 'user', content: input };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setLoading(true);
    try {
      const { data } = await aiApi.chat(userMsg.content);
      setMessages((prev) => [
        ...prev,
        { role: 'assistant', content: data.answer, provider: data.provider, durationMs: data.durationMs },
      ]);
    } catch {
      setMessages((prev) => [
        ...prev,
        { role: 'assistant', content: 'Ошибка при обращении к AI-провайдеру.' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col p-6">
      <h1 className="mb-2 text-2xl font-bold">AI-помощник</h1>

      {isAdmin && (
        <div className="mb-4 flex items-start gap-2 rounded-lg bg-primary-50 p-3 text-sm text-primary-800">
          <Info size={18} className="mt-0.5 shrink-0" />
          <p>
            Текущий provider: <strong>{status?.provider || '...'}</strong>
            {status?.provider === 'ollama' && status.model ? <> · модель <strong>{status.model}</strong></> : null}
            {status?.provider === 'ollama' && status.baseUrl ? <> · {status.baseUrl}</> : null}.
          </p>
        </div>
      )}

      <div className="flex min-h-0 flex-1 flex-col rounded-xl bg-white shadow-sm">
        <div className="flex justify-end border-b px-4 py-3">
          <Button
            size="sm"
            variant="ghost"
            onClick={() => setMessages([])}
            disabled={messages.length === 0 || loading}
          >
            <Trash2 size={16} />
            Очистить чат
          </Button>
        </div>
        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          {messages.length === 0 && (
            <div className="flex flex-col items-center justify-center py-12 text-slate-400">
              <Bot size={48} className="mb-2" />
              <p>Задайте вопрос AI-помощнику</p>
            </div>
          )}
          {messages.map((msg, i) => (
            <div key={i} className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}>
              <div
                className={`max-w-lg rounded-2xl px-4 py-3 text-sm whitespace-pre-wrap ${
                  msg.role === 'user' ? 'bg-primary-600 text-white' : 'bg-slate-100'
                }`}
              >
                {msg.content}
                {isAdmin && msg.provider && (
                  <p className="mt-1 text-xs opacity-60">
                    {msg.provider} · {msg.durationMs}ms
                  </p>
                )}
              </div>
            </div>
          ))}
          {loading && <p className="text-sm text-slate-400">Думаю...</p>}
          <div ref={messagesEndRef} />
        </div>
        <div className="flex gap-2 border-t p-4">
          <Input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleSend()}
            placeholder="Ваш вопрос..."
            className="flex-1"
          />
          <Button onClick={handleSend} disabled={loading}>Отправить</Button>
        </div>
      </div>
    </div>
  );
}
