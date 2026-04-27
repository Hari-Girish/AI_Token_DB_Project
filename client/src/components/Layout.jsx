import { Outlet, NavLink, useNavigate } from 'react-router-dom';

const navItems = [
  { to: '/dashboard', label: 'Dashboard' },
  { to: '/companies', label: 'Companies' },
  { to: '/departments', label: 'Departments' },
  { to: '/employees', label: 'Employees' },
  { to: '/personal-users', label: 'Personal Users' },
  { to: '/vendors', label: 'Vendors' },
  { to: '/models', label: 'Models' },
  { to: '/plans', label: 'Plans' },
  { to: '/sql', label: 'SQL Console' },
];

export default function Layout() {
  const navigate = useNavigate();
  const logout = () => { localStorage.removeItem('token'); navigate('/login'); };

  return (
    <div className="flex h-screen" style={{ background: '#0d1117' }}>
      <aside className="w-56 flex flex-col border-r" style={{ background: '#161b22', borderColor: '#30363d' }}>
        <div className="p-4 border-b" style={{ borderColor: '#30363d' }}>
          <div className="flex items-center gap-2">
            <div className="w-7 h-7 rounded bg-blue-600 flex items-center justify-center text-white text-xs font-bold">T</div>
            <div>
              <p className="font-semibold text-white text-sm">Token Tracker</p>
              <p className="text-xs" style={{ color: '#8b949e' }}>Admin Console</p>
            </div>
          </div>
        </div>
        <nav className="flex-1 p-2 space-y-0.5 mt-1">
          {navItems.map(({ to, label }) => (
            <NavLink key={to} to={to}
              className={({ isActive }) =>
                `block px-3 py-2 rounded-md text-sm transition-colors ${
                  isActive
                    ? 'bg-blue-600 text-white font-medium'
                    : 'hover:bg-white/5 hover:text-white'
                }`
              }
              style={({ isActive }) => isActive ? {} : { color: '#8b949e' }}
            >
              {label}
            </NavLink>
          ))}
        </nav>
        <button onClick={logout}
          className="p-4 text-sm text-left border-t transition-colors hover:text-red-400"
          style={{ color: '#8b949e', borderColor: '#30363d' }}>
          Logout
        </button>
      </aside>
      <main className="flex-1 overflow-auto p-6" style={{ background: '#0d1117' }}>
        <Outlet />
      </main>
    </div>
  );
}
