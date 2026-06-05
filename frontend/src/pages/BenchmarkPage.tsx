import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { benchmarkApi } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import { Download, Database, Play, Trash2 } from 'lucide-react';

interface EngineStats {
  count: number;
  avgMs: number;
  p50Ms: number;
  p95Ms: number;
}

interface Summary {
  engineStats: Record<string, EngineStats>;
  recentComparisons: Array<{
    id: number;
    queryText: string;
    mongoDurationMs: number;
    elasticDurationMs: number;
    fasterEngine: string;
    createdAt: string;
  }>;
  totalBenchmarks: number;
}

const ENGINE_LABELS: Record<string, string> = {
  MONGODB: 'MongoDB',
  ELASTICSEARCH: 'Elasticsearch',
};

const PRESETS = [
  { label: 'Малый (1K msg)', users: 10, chats: 50, messagesPerChat: 20 },
  { label: 'Средний (10K msg)', users: 10, chats: 50, messagesPerChat: 200 },
  { label: 'Большой (100K msg)', users: 20, chats: 100, messagesPerChat: 1000 },
];

export default function BenchmarkPage() {
  const [seeding, setSeeding] = useState(false);
  const [seedStatus, setSeedStatus] = useState('');
  const [benchmarksPage, setBenchmarksPage] = useState(0);
  const queryClient = useQueryClient();

  const { data: summary } = useQuery({
    queryKey: ['benchmark-summary'],
    queryFn: () => benchmarkApi.summary().then((r) => r.data as Summary),
    refetchInterval: 15000,
  });

  const { data: benchmarksResponse } = useQuery({
    queryKey: ['benchmarks', benchmarksPage],
    queryFn: () => benchmarkApi.list(benchmarksPage, 50).then((r) => r.data),
  });
  const benchmarks = benchmarksResponse?.content || [];

  const handleSeed = async (users: number, chats: number, messagesPerChat: number) => {
    setSeeding(true);
    setSeedStatus('Генерация данных...');
    try {
      const { data } = await benchmarkApi.seed(users, chats, messagesPerChat);
      setSeedStatus(`Создано: ${data.usersCreated} users, ${data.chatsCreated} chats, ${data.messagesCreated} messages`);
      queryClient.invalidateQueries({ queryKey: ['benchmark-summary'] });
      queryClient.invalidateQueries({ queryKey: ['benchmarks'] });
    } catch (e) {
      setSeedStatus('Ошибка генерации данных');
    } finally {
      setSeeding(false);
    }
  };

  const handleExport = async () => {
    const { data } = await benchmarkApi.exportCsv();
    const url = URL.createObjectURL(data);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'benchmarks.csv';
    a.click();
  };

  const handleClearSeed = async () => {
    setSeeding(true);
    setSeedStatus('Очистка сгенерированных данных...');
    try {
      const { data } = await benchmarkApi.clearSeed();
      setSeedStatus(`Удалено: ${data.usersDeleted || 0} users, ${data.chatsDeleted || 0} chats, ${data.messagesDeleted || 0} messages`);
      queryClient.invalidateQueries({ queryKey: ['benchmark-summary'] });
      queryClient.invalidateQueries({ queryKey: ['benchmarks'] });
    } catch {
      setSeedStatus('Ошибка очистки данных');
    } finally {
      setSeeding(false);
    }
  };

  const chartData = summary?.recentComparisons.slice(0, 20).map((c, i) => ({
    name: `#${i + 1}`,
    MongoDB: c.mongoDurationMs,
    Elasticsearch: c.elasticDurationMs,
  })) || [];

  const statsData = summary?.engineStats
    ? Object.entries(summary.engineStats).map(([engine, stats]) => ({
        engine: ENGINE_LABELS[engine] || engine,
        avg: Math.round(stats.avgMs),
        p50: stats.p50Ms,
        p95: stats.p95Ms,
      }))
    : [];

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Бенчмарки поиска</h1>
          <p className="text-sm text-slate-500">Сравнение скорости поиска в MongoDB и Elasticsearch</p>
        </div>
        <div className="flex gap-2">
          <Button variant="secondary" onClick={handleExport}>
            <Download size={16} className="mr-2" /> Экспорт CSV
          </Button>
          <Button variant="danger" onClick={handleClearSeed} disabled={seeding}>
            <Trash2 size={16} className="mr-2" /> Очистить seed
          </Button>
        </div>
      </div>

      <div className="mb-6 rounded-xl bg-white p-4 shadow-sm">
        <h2 className="mb-3 flex items-center gap-2 font-semibold">
          <Database size={18} /> Генерация тестовых данных
        </h2>
        <p className="mb-3 text-sm text-slate-500">
          Данные сохраняются в MongoDB (пользователи, чаты, сообщения) и индексируются в Elasticsearch для поиска и бенчмарков.
        </p>
        <div className="flex flex-wrap gap-2">
          {PRESETS.map((p) => (
            <Button
              key={p.label}
              size="sm"
              variant="secondary"
              disabled={seeding}
              onClick={() => handleSeed(p.users, p.chats, p.messagesPerChat)}
            >
              <Play size={14} className="mr-1" /> {p.label}
            </Button>
          ))}
        </div>
        {seedStatus && <p className="mt-2 text-sm text-slate-600">{seedStatus}</p>}
      </div>

      <div className="mb-6 grid gap-4 md:grid-cols-3">
        {Object.entries(summary?.engineStats || {}).map(([engine, stats]) => (
          <div key={engine} className="rounded-xl bg-white p-4 shadow-sm">
            <h3 className="font-semibold">{ENGINE_LABELS[engine] || engine}</h3>
            <div className="mt-2 grid grid-cols-2 gap-2 text-sm">
              <div>Запросов: <strong>{stats.count}</strong></div>
              <div>Среднее: <strong>{stats.avgMs.toFixed(1)} ms</strong></div>
              <div>p50: <strong>{stats.p50Ms} ms</strong></div>
              <div>p95: <strong>{stats.p95Ms} ms</strong></div>
            </div>
          </div>
        ))}
      </div>

      {chartData.length > 0 && (
        <div className="mb-6 rounded-xl bg-white p-4 shadow-sm">
          <h2 className="mb-4 font-semibold">Сравнение последних запросов (ms)</h2>
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="name" />
              <YAxis />
              <Tooltip />
              <Legend />
              <Bar dataKey="MongoDB" fill="#2563eb" />
              <Bar dataKey="Elasticsearch" fill="#16a34a" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}

      {statsData.length > 0 && (
        <div className="mb-6 rounded-xl bg-white p-4 shadow-sm">
          <h2 className="mb-1 font-semibold">Средняя скорость поиска по движкам</h2>
          <p className="mb-4 text-sm text-slate-500">
            По горизонтали — MongoDB и Elasticsearch. Столбцы — время ответа (мс): среднее, медиана (p50) и p95.
          </p>
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={statsData}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="engine" />
              <YAxis unit=" ms" />
              <Tooltip formatter={(value: number) => [`${value} ms`, '']} />
              <Legend />
              <Bar dataKey="avg" name="Среднее" fill="#2563eb" />
              <Bar dataKey="p50" name="p50" fill="#16a34a" />
              <Bar dataKey="p95" name="p95" fill="#dc2626" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}

      <div className="rounded-xl bg-white p-4 shadow-sm">
        <h2 className="mb-3 font-semibold">
          Последние замеры ({benchmarksResponse?.totalElements ?? benchmarks.length})
        </h2>
        <p className="mb-3 text-xs text-slate-500">
          Таблица замеров хранится в PostgreSQL и не участвует в сравнении движков поиска.
        </p>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b text-left text-slate-500">
                <th className="pb-2 pr-4">Движок</th>
                <th className="pb-2 pr-4">Запрос</th>
                <th className="pb-2 pr-4">Тип</th>
                <th className="pb-2 pr-4">Результаты</th>
                <th className="pb-2">Время (ms)</th>
              </tr>
            </thead>
            <tbody>
              {(benchmarks as Array<{ id: number; searchEngine: string; queryText: string; entityType: string; resultCount: number; durationMs: number }>)
                .slice(0, 20)
                .map((b) => (
                  <tr key={b.id} className="border-b border-slate-100">
                    <td className="py-2 pr-4">{b.searchEngine}</td>
                    <td className="py-2 pr-4 max-w-xs truncate">{b.queryText}</td>
                    <td className="py-2 pr-4">{b.entityType}</td>
                    <td className="py-2 pr-4">{b.resultCount}</td>
                    <td className="py-2">{b.durationMs}</td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
        {benchmarksResponse && benchmarksResponse.totalPages > 1 && (
          <div className="mt-4 flex items-center justify-between text-sm text-slate-500">
            <span>Страница {benchmarksResponse.page + 1} из {benchmarksResponse.totalPages}</span>
            <div className="flex gap-2">
              <Button size="sm" variant="secondary" disabled={benchmarksResponse.first} onClick={() => setBenchmarksPage((p) => p - 1)}>
                Назад
              </Button>
              <Button size="sm" variant="secondary" disabled={benchmarksResponse.last} onClick={() => setBenchmarksPage((p) => p + 1)}>
                Вперёд
              </Button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
