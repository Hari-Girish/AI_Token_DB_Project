import { useState } from 'react';
import { runSqlQuery, runSqlTransaction } from '../api/sql';

const starterSql = `SELECT vendor_id, vendor_name, vendor_address
FROM Vendors
ORDER BY vendor_id;`;

function getCellValue(value) {
  if (value === null || value === undefined) return '';
  if (typeof value === 'object') return JSON.stringify(value);
  return String(value);
}

export default function SqlConsole() {
  const [sql, setSql] = useState(starterSql);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const isTransaction = sql.trim().toUpperCase().startsWith('BEGIN');

  const run = async () => {
    setLoading(true);
    setError('');

    try {
      setResult(isTransaction ? await runSqlTransaction(sql) : await runSqlQuery(sql));
    } catch (err) {
      setResult(null);
      setError(err.response?.data?.error || 'SQL query failed.');
    } finally {
      setLoading(false);
    }
  };

  const columns = result?.columns || [];
  const rows = result?.rows || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-950">SQL Console</h1>
          <p className="mt-1 text-sm text-slate-600">
            Run SELECT, INSERT, UPDATE, DELETE, or BEGIN TRANSACTION blocks against the token usage database.
          </p>
        </div>
        <button
          className="inline-flex h-10 items-center justify-center rounded-md bg-blue-600 px-4 text-sm font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-slate-300"
          disabled={loading || !sql.trim()}
          type="button"
          onClick={run}
        >
          {loading ? 'Running...' : 'Run Query'}
        </button>
      </div>

      <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <label className="grid gap-2">
          <span className="text-base font-semibold text-slate-950">Query</span>
          <textarea
            className="min-h-56 w-full resize-y rounded-md border border-slate-300 bg-white p-3 font-mono text-sm leading-6 text-slate-950 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            spellCheck="false"
            value={sql}
            onChange={(event) => setSql(event.target.value)}
          />
        </label>
        {error && (
          <p className="mt-3 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
            {error}
          </p>
        )}
      </section>

      {result && (
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <h2 className="text-base font-semibold text-slate-950">Results</h2>
            <p className="text-sm text-slate-500">
              {result.rowCount ?? rows.length} rows
            </p>
          </div>

          {columns.length > 0 ? (
            <div className="mt-4 overflow-auto rounded-md border border-slate-200">
              <table className="min-w-full border-collapse text-left text-sm">
                <thead className="bg-slate-50 text-slate-700">
                  <tr>
                    {columns.map((column) => (
                      <th
                        className="whitespace-nowrap border-b border-slate-200 px-3 py-2 font-semibold"
                        key={column}
                      >
                        {column}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {rows.length > 0 ? (
                    rows.map((row, rowIndex) => (
                      <tr className="border-t border-slate-100" key={rowIndex}>
                        {columns.map((column) => (
                          <td
                            className="whitespace-nowrap px-3 py-2 font-mono text-xs text-slate-800"
                            key={column}
                          >
                            {getCellValue(row[column])}
                          </td>
                        ))}
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td
                        className="px-3 py-6 text-center text-sm text-slate-500"
                        colSpan={columns.length}
                      >
                        Query returned no rows.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="mt-4 text-sm text-slate-500">
              Query completed without tabular results.
            </p>
          )}
        </section>
      )}
    </div>
  );
}
