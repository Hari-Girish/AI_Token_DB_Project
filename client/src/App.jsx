import { Navigate, Route, Routes } from 'react-router-dom';

import Layout from './components/Layout.jsx';
import Companies from './pages/Companies.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Departments from './pages/Departments.jsx';
import Employees from './pages/Employees.jsx';
import Models from './pages/Models.jsx';
import PersonalUsers from './pages/PersonalUsers.jsx';
import Plans from './pages/Plans.jsx';
import SqlConsole from './pages/SqlConsole.jsx';
import Vendors from './pages/Vendors.jsx';
import { Button } from './components/ui/button.jsx';

function NotFound() {
  return (
    <div className="flex min-h-[60vh] flex-col items-center justify-center gap-4 text-center">
      <div>
        <h1 className="text-2xl font-semibold text-slate-950">Page not found</h1>
        <p className="mt-1 text-sm text-slate-600">The requested route does not exist.</p>
      </div>
      <Button asChild>
        <a href="/">Go to dashboard</a>
      </Button>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Dashboard />} />
        <Route path="/companies" element={<Companies />} />
        <Route path="/departments" element={<Departments />} />
        <Route path="/employees" element={<Employees />} />
        <Route path="/models" element={<Models />} />
        <Route path="/personal-users" element={<PersonalUsers />} />
        <Route path="/plans" element={<Plans />} />
        <Route path="/sql" element={<SqlConsole />} />
        <Route path="/vendors" element={<Vendors />} />
        <Route path="*" element={<NotFound />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
