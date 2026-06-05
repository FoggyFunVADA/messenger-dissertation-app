import { useState } from 'react';
import { searchApi, type CompareResponse, type SearchResponse } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Clock, Database, Search, X } from 'lucide-react';
import { useAuthStore } from '@/store/authStore';

type EntityType = 'ALL' | 'MESSAGE' | 'CHAT';
type SearchMode = 'elastic' | 'mongo' | 'compare';

export default function SearchPage() {
  const role = useAuthStore((s) => s.role);
  const isAdmin = role === 'ADMIN';
  const [query, setQuery] = useState('');
  const [entityType, setEntityType] = useState<EntityType>('ALL');
  const [mode, setMode] = useState<SearchMode>('elastic');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [searchResult, setSearchResult] = useState<SearchResponse | null>(null);
  const [compareResult, setCompareResult] = useState<CompareResponse | null>(null);

  const typeLabel = (type: string) => ({
    MESSAGE: 'Сообщение',
    CHAT: 'Чат',
  }[type] || type);

  const handleSearch = async (nextPage = 0) => {
    if (!isAdmin && !query.trim()) return;
    setLoading(true);
    setPage(nextPage);
    setSearchResult(null);
    setCompareResult(null);
    try {
      if (isAdmin && mode === 'compare') {
        const { data } = await searchApi.compare(query, entityType);
        setCompareResult(data);
      } else if (isAdmin && mode === 'mongo') {
        const { data } = await searchApi.mongo(query, entityType, nextPage, 50);
        setSearchResult(data);
      } else {
        const { data } = isAdmin
          ? await searchApi.elastic(query, entityType, nextPage, 50)
          : await searchApi.default(query, entityType, nextPage, 20);
        setSearchResult(data);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleClear = () => {
    setQuery('');
    setPage(0);
    setSearchResult(null);
    setCompareResult(null);
  };

  const renderResults = (result: SearchResponse, showHighlight = false) => (
    <div>
      <div className="mb-4 flex gap-4 rounded-lg bg-slate-100 p-3 text-sm">
        {isAdmin && (
          <>
            <span className="flex items-center gap-1">
              <Database size={14} /> {result.engine}
            </span>
            <span className="flex items-center gap-1">
              <Clock size={14} /> {result.durationMs} ms
            </span>
          </>
        )}
        <span className="flex items-center gap-1">
          <Search size={14} /> {result.totalElements ?? result.resultCount} результатов
        </span>
      </div>
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b text-left text-slate-500">
            <th className="pb-2">Тип</th>
            <th className="pb-2">Содержимое</th>
            <th className="pb-2">Дата</th>
          </tr>
        </thead>
        <tbody>
          {result.results.map((r, i) => (
            <tr key={i} className="border-b border-slate-100">
              <td className="py-2 pr-4 font-medium">{typeLabel(r.entityType)}</td>
              <td className="py-2">
                {showHighlight && r.highlight ? (
                  <span dangerouslySetInnerHTML={{ __html: r.highlight }} className="bg-yellow-100" />
                ) : (
                  r.content || r.title
                )}
              </td>
              <td className="py-2 text-slate-400">
                {r.createdAt ? new Date(r.createdAt).toLocaleString() : '—'}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {result.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between text-sm text-slate-500">
          <span>Страница {result.page + 1} из {result.totalPages}</span>
          <div className="flex gap-2">
            <Button size="sm" variant="secondary" disabled={result.first || loading} onClick={() => handleSearch(page - 1)}>
              Назад
            </Button>
            <Button size="sm" variant="secondary" disabled={result.last || loading} onClick={() => handleSearch(page + 1)}>
              Вперёд
            </Button>
          </div>
        </div>
      )}
    </div>
  );

  return (
    <div className="h-full overflow-y-auto p-6">
      <h1 className="mb-2 text-2xl font-bold">Поиск</h1>
      <p className="mb-6 text-sm text-slate-500">
        {isAdmin
          ? 'Поиск только по сгенерированным benchmark-данным. Пустой запрос показывает весь seed-набор.'
          : 'Поиск только по вашим чатам и сообщениям в них'}
      </p>

      <div className="mb-6 rounded-xl bg-white p-4 shadow-sm">
        <div className="mb-4 flex flex-wrap gap-4">
          {isAdmin && (
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-500">Источник</label>
              <select
                value={mode}
                onChange={(e) => setMode(e.target.value as SearchMode)}
                className="rounded-lg border px-3 py-2 text-sm"
              >
                <option value="elastic">Elasticsearch</option>
                <option value="mongo">MongoDB</option>
                <option value="compare">Сравнить MongoDB / Elasticsearch</option>
              </select>
            </div>
          )}
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-500">Тип сущности</label>
            <select
              value={entityType}
              onChange={(e) => setEntityType(e.target.value as EntityType)}
              className="rounded-lg border px-3 py-2 text-sm"
            >
              <option value="ALL">Все</option>
              <option value="MESSAGE">Сообщения</option>
              <option value="CHAT">Чаты</option>
            </select>
          </div>
        </div>
        <div className="flex gap-2">
          <Input
            placeholder={isAdmin ? 'Запрос (пусто = весь seed)...' : 'Поисковый запрос...'}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleSearch(0)}
            className="flex-1"
          />
          <Button onClick={() => handleSearch(0)} disabled={loading || (!isAdmin && !query.trim())}>
            {loading ? 'Поиск...' : isAdmin && !query.trim() ? 'Показать seed' : 'Искать'}
          </Button>
          {(searchResult || compareResult || query) && (
            <Button type="button" variant="secondary" onClick={handleClear} disabled={loading}>
              <X size={16} />
              Очистить
            </Button>
          )}
        </div>
      </div>

      {isAdmin && compareResult && (
        <div className="mb-6 space-y-6">
          <div className="rounded-xl bg-green-50 p-4 text-sm">
            Быстрее: <strong>{compareResult.fasterEngine}</strong>. История сравнений сохраняется в PostgreSQL и видна в бенчмарках.
          </div>
          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-xl bg-white p-4 shadow-sm">
              <h3 className="mb-3 font-semibold">MongoDB</h3>
              {renderResults(compareResult.mongo)}
            </div>
            <div className="rounded-xl bg-white p-4 shadow-sm">
              <h3 className="mb-3 font-semibold">Elasticsearch</h3>
              {renderResults(compareResult.elasticsearch, true)}
            </div>
          </div>
        </div>
      )}

      {searchResult && (
        <div className="rounded-xl bg-white p-4 shadow-sm">
          {renderResults(searchResult, searchResult.engine === 'ELASTICSEARCH')}
        </div>
      )}
    </div>
  );
}
