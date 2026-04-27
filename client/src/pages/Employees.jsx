import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createEmployee, deleteEmployee, getEmployees, updateEmployee } from '../api/employees';

const emptyEmployee = {
  ssn: '',
  department_id: '',
  chat_history_id: '',
  name: '',
};

function optionalNumber(value) {
  return value === '' || value === null || value === undefined ? null : Number(value);
}

function EmployeeForm({ editing, form, onCancel, onChange, onSubmit }) {
  return (
    <form className="grid gap-4 rounded-lg border border-slate-200 bg-white p-4 shadow-sm" onSubmit={onSubmit}>
      <h2 className="text-base font-semibold text-slate-950">{editing ? 'Edit Employee' : 'Add Employee'}</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <div className="grid gap-2">
          <Label htmlFor="ssn">SSN</Label>
          <Input
            disabled={Boolean(editing)}
            id="ssn"
            name="ssn"
            placeholder="XXX-XX-XXXX"
            required
            value={form.ssn}
            onChange={onChange}
          />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="department_id">Department ID</Label>
          <Input id="department_id" name="department_id" required type="number" value={form.department_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="chat_history_id">Chat History ID</Label>
          <Input id="chat_history_id" name="chat_history_id" type="number" value={form.chat_history_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="name">Name</Label>
          <Input id="name" name="name" required value={form.name} onChange={onChange} />
        </div>
      </div>
      <div className="flex gap-2">
        <Button type="submit">{editing ? 'Save Changes' : 'Add Employee'}</Button>
        {editing && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export default function Employees() {
  const [employees, setEmployees] = useState([]);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyEmployee);
  const [error, setError] = useState('');

  const load = async () => {
    setEmployees(await getEmployees());
  };

  useEffect(() => {
    load().catch(() => setError('Unable to load employees.'));
  }, []);

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const startEdit = (employee) => {
    setEditing(employee);
    setForm({
      ssn: employee.ssn ?? '',
      department_id: employee.department_id ?? '',
      chat_history_id: employee.chat_history_id ?? '',
      name: employee.name ?? '',
    });
  };

  const resetForm = () => {
    setEditing(null);
    setForm(emptyEmployee);
  };

  const saveEmployee = async (event) => {
    event.preventDefault();
    setError('');
    const payload = {
      ssn: form.ssn,
      department_id: optionalNumber(form.department_id),
      chat_history_id: optionalNumber(form.chat_history_id),
      name: form.name,
    };

    try {
      if (editing) {
        await updateEmployee(editing.ssn, payload);
      } else {
        await createEmployee(payload);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to save employee.');
    }
  };

  const removeEmployee = async (employee) => {
    if (!window.confirm(`Delete ${employee.name}?`)) return;
    setError('');
    try {
      await deleteEmployee(employee.ssn);
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to delete employee.');
    }
  };

  const columns = [
    { key: 'ssn', header: 'SSN' },
    { key: 'name', header: 'Name' },
    { key: 'company_name', header: 'Company' },
    { key: 'department_name', header: 'Department' },
    {
      key: 'actions',
      header: 'Actions',
      render: (_, row) => (
        <div className="flex justify-end gap-2">
          <Button size="sm" variant="outline" onClick={() => startEdit(row)}>
            Edit
          </Button>
          <Button size="sm" variant="destructive" onClick={() => removeEmployee(row)}>
            Delete
          </Button>
        </div>
      ),
      align: 'right',
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-950">Employees</h1>
        {error && <p className="mt-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
      </div>
      <EmployeeForm editing={editing} form={form} onCancel={resetForm} onChange={onChange} onSubmit={saveEmployee} />
      <DataTable columns={columns} data={employees} emptyMessage="No employees found." />
    </div>
  );
}
