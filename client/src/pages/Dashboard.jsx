import { useEffect, useState } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell, Legend,
} from 'recharts';
import { Button } from '@/components/ui/button';
import {
  getSummary, getEmployeeSpend, getTopEmployee,
  getDepartmentTokens, getTopModel,
  getVendorDistribution, getModelLeaderboard,
} from '../api/reports';

const CARD_STYLE = { background: '#161b22', border: '1px solid #30363d', borderRadius: '10px' };
const VENDOR_COLORS = ['#3b82f6', '#8b5cf6', '#10b981', '#f59e0b'];

function StatCard({ label, value, sub }) {
  return (
    <div className="p-5" style={CARD_STYLE}>
      <p className="text-xs uppercase tracking-wider mb-2" style={{ color: '#8b949e' }}>{label}</p>
      <p className="text-3xl font-bold text-white">{value ?? '—'}</p>
      {sub && <p className="text-xs mt-1 text-green-400">{sub}</p>}
    </div>
  );
}

function DarkInput({ value, onChange, placeholder }) {
  return (
    <input
      className="w-full px-3 py-1.5 rounded-md text-sm outline-none"
      style={{ background: '#0d1117', border: '1px solid #30363d', color: '#e6edf3' }}
      value={value} onChange={onChange} placeholder={placeholder}
    />
  );
}

function QueryCard({ title, children }) {
  return (
    <div className="p-4 space-y-3" style={CARD_STYLE}>
      <p className="text-sm font-semibold text-white">{title}</p>
      {children}
    </div>
  );
}

export default function Dashboard() {
  const [summary, setSummary] = useState({});
  const [deptData, setDeptData] = useState([]);
  const [vendorData, setVendorData] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);

  const [spendP, setSpendP] = useState({ name: 'Alex Moore', department: 'Sales', company: 'Lighthouse Media' });
  const [spendR, setSpendR] = useState(null);
  const [topEmpP, setTopEmpP] = useState({ company: 'Northwind Analytics', start: '2026-01-01', end: '2026-12-31' });
  const [topEmpR, setTopEmpR] = useState(null);
  const [deptP, setDeptP] = useState({ company: '', region: '', start: '2026-01-01', end: '2026-12-31' });
  const [deptR, setDeptR] = useState([]);
  const [modelP, setModelP] = useState({ company: 'Meta' });
  const [modelR, setModelR] = useState(null);

  useEffect(() => {
    getSummary().then(setSummary).catch(() => {});
    getVendorDistribution().then(setVendorData).catch(() => {});
    getModelLeaderboard().then(setLeaderboard).catch(() => {});
    getDepartmentTokens({ company: '', region: '', start: '2026-01-01', end: '2026-12-31' })
      .then(setDeptData).catch(() => {});
  }, []);

  const tooltipStyle = { background: '#161b22', border: '1px solid #30363d', color: '#e6edf3' };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-white">Company AI Usage</h1>
        <p className="text-sm mt-0.5" style={{ color: '#8b949e' }}>Token usage and cost analytics across all teams</p>
      </div>

      {/* Stat Cards */}
      <div className="grid grid-cols-4 gap-4">
        <StatCard label="Total Companies" value={summary.companies} />
        <StatCard label="Total Tokens" value={summary.total_tokens?.toLocaleString()} sub="across all prompts" />
        <StatCard label="Active Vendors" value={summary.vendors} />
        <StatCard label="Active Employees" value={summary.employees} />
      </div>

      {/* Dept bar + Vendor donut */}
      <div className="grid grid-cols-5 gap-4">
        <div className="col-span-3 p-5" style={CARD_STYLE}>
          <p className="text-sm font-semibold text-white mb-1">Usage by Department</p>
          <p className="text-xs mb-4" style={{ color: '#8b949e' }}>Token distribution across all departments</p>
          <ResponsiveContainer width="100%" height={220}>
            <BarChart data={deptData} margin={{ top: 0, right: 0, left: -20, bottom: 0 }}>
              <XAxis dataKey="department_name" tick={{ fill: '#8b949e', fontSize: 12 }} axisLine={false} tickLine={false} />
              <YAxis tick={{ fill: '#8b949e', fontSize: 12 }} axisLine={false} tickLine={false} />
              <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'rgba(255,255,255,0.04)' }} />
              <Bar dataKey="total_tokens" fill="#3b82f6" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="col-span-2 p-5" style={CARD_STYLE}>
          <p className="text-sm font-semibold text-white mb-1">Vendor Distribution</p>
          <p className="text-xs mb-2" style={{ color: '#8b949e' }}>Token share by AI vendor</p>
          <ResponsiveContainer width="100%" height={200}>
            <PieChart>
              <Pie data={vendorData} dataKey="total_tokens" nameKey="vendor_name"
                cx="50%" cy="50%" innerRadius={55} outerRadius={85} paddingAngle={3}>
                {vendorData.map((_, i) => (
                  <Cell key={i} fill={VENDOR_COLORS[i % VENDOR_COLORS.length]} />
                ))}
              </Pie>
              <Tooltip contentStyle={tooltipStyle}
                formatter={(v, n) => [v?.toLocaleString() + ' tokens', n]} />
              <Legend iconType="circle" iconSize={8}
                formatter={(v) => <span style={{ color: '#8b949e', fontSize: 12 }}>{v}</span>} />
            </PieChart>
          </ResponsiveContainer>
          <div className="mt-2 space-y-1">
            {vendorData.map((v, i) => (
              <div key={i} className="flex justify-between text-xs" style={{ color: '#8b949e' }}>
                <span className="flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full inline-block" style={{ background: VENDOR_COLORS[i % VENDOR_COLORS.length] }} />
                  {v.vendor_name}
                </span>
                <span className="text-white">{v.percentage}%</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Model Leaderboard */}
      <div className="p-5" style={CARD_STYLE}>
        <div className="flex justify-between items-center mb-4">
          <p className="text-sm font-semibold text-white">Model Performance Leaderboard</p>
          <span className="text-xs text-blue-400">Top 5 by token usage</span>
        </div>
        <div className="space-y-3">
          {leaderboard.length === 0 && (
            <p className="text-sm" style={{ color: '#8b949e' }}>No data yet.</p>
          )}
          {leaderboard.map((m) => (
            <div key={m.rank} className="flex items-center gap-4">
              <span className="w-7 h-7 rounded-md flex items-center justify-center text-xs font-bold text-white flex-shrink-0"
                style={{ background: m.rank === 1 ? '#3b82f6' : '#21262d' }}>
                {String(m.rank).padStart(2, '0')}
              </span>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-white truncate">{m.model_name}</p>
                <p className="text-xs" style={{ color: '#8b949e' }}>via {m.vendor_name}</p>
              </div>
              <span className="text-sm font-semibold text-white">{m.total_tokens?.toLocaleString()} tokens</span>
            </div>
          ))}
        </div>
      </div>

      {/* 4 Query Cards */}
      <div>
        <p className="text-sm font-semibold text-white mb-3">Analytical Reports</p>
        <div className="grid grid-cols-2 gap-4">

          <QueryCard title="Token Spend Per Employee">
            <div className="grid grid-cols-3 gap-2">
              {['name', 'department', 'company'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={spendP[k]} onChange={e => setSpendP(p => ({ ...p, [k]: e.target.value }))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getEmployeeSpend(spendP).then(setSpendR).catch(() => {})}>Run Query</Button>
            {spendR !== null && (
              <p className="text-sm">Total tokens: <span className="text-blue-400 font-semibold">{spendR?.total_tokens ?? 0}</span></p>
            )}
          </QueryCard>

          <QueryCard title="Top Token User by Company">
            <div className="grid grid-cols-3 gap-2">
              {['company', 'start', 'end'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={topEmpP[k]} onChange={e => setTopEmpP(p => ({ ...p, [k]: e.target.value }))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getTopEmployee(topEmpP).then(setTopEmpR).catch(() => {})}>Run Query</Button>
            {topEmpR && (
              <p className="text-sm">
                <span className="text-white font-medium">{topEmpR.name}</span>
                <span style={{ color: '#8b949e' }}> — </span>
                <span className="text-blue-400 font-semibold">{topEmpR.total_tokens?.toLocaleString()} tokens</span>
              </p>
            )}
          </QueryCard>

          <QueryCard title="Tokens by Department + Region">
            <div className="grid grid-cols-4 gap-2">
              {['company', 'region', 'start', 'end'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={deptP[k]} onChange={e => setDeptP(p => ({ ...p, [k]: e.target.value }))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getDepartmentTokens(deptP).then(r => { setDeptR(r); setDeptData(r); }).catch(() => {})}>Run Query</Button>
            {deptR.length > 0 && (
              <div className="space-y-1">
                {deptR.map(d => (
                  <div key={d.department_name} className="flex justify-between text-xs">
                    <span style={{ color: '#8b949e' }}>{d.department_name}</span>
                    <span className="text-blue-400 font-medium">{d.total_tokens?.toLocaleString()}</span>
                  </div>
                ))}
              </div>
            )}
          </QueryCard>

          <QueryCard title="Most-Used Model per Company">
            <div>
              <p className="text-xs mb-1" style={{ color: '#8b949e' }}>company</p>
              <DarkInput value={modelP.company} onChange={e => setModelP({ company: e.target.value })} />
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getTopModel(modelP).then(setModelR).catch(() => {})}>Run Query</Button>
            {modelR && (
              <div className="space-y-1 text-sm">
                <p className="text-white font-medium">{modelR.model_name}</p>
                <div className="flex gap-4">
                  <span style={{ color: '#8b949e' }}>{modelR.prompt_count} prompts</span>
                  <span className="text-blue-400">{modelR.total_tokens?.toLocaleString()} tokens</span>
                  <span className="text-green-400">${Number(modelR.total_spend).toFixed(4)}</span>
                </div>
              </div>
            )}
          </QueryCard>

        </div>
      </div>
    </div>
  );
}
