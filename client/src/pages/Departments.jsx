import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createDepartment, deleteDepartment, getDepartments, updateDepartment } from '../api/departments';

const emptyDepartment = {
  department_id: '',
  company_id: '',
  department_name: '',
  region: '',
};

function toNumber(value) {
  return value === '' || value === null || value === undefined ? null : Number(value);
}

function DepartmentForm({ editing, form, onCancel, onChange, onSubmit }) {
  return (
    <form className="grid gap-4 rounded-lg border border-slate-200 bg-white p-4 shadow-sm" onSubmit={onSubmit}>
      <h2 className="text-base font-semibold text-slate-950">{editing ? 'Edit Department' : 'Add Department'}</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <div className="grid gap-2">
          <Label htmlFor="department_id">Department ID</Label>
          <Input
            disabled={Boolean(editing)}
            id="department_id"
            name="department_id"
            required
            type="number"
            value={form.department_id}
            onChange={onChange}
          />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="company_id">Company ID</Label>
          <Input id="company_id" name="company_id" required type="number" value={form.company_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="department_name">Department Name</Label>
          <Input id="department_name" name="department_name" required value={form.department_name} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="region">Region</Label>
          <Input id="region" name="region" value={form.region} onChange={onChange} />
        </div>
      </div>
      <div className="flex gap-2">
        <Button type="submit">{editing ? 'Save Changes' : 'Add Department'}</Button>
        {editing && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export default function Departments() {
  const [departments, setDepartments] = useState([]);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyDepartment);
  const [error, setError] = useState('');

  const load = async () => {
    setDepartments(await getDepartments());
  };

  useEffect(() => {
    load().catch(() => setError('Unable to load departments.'));
  }, []);

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const startEdit = (department) => {
    setEditing(department);
    setForm({
      department_id: department.department_id ?? '',
      company_id: department.company_id ?? '',
      department_name: department.department_name ?? '',
      region: department.region ?? '',
    });
  };

  const resetForm = () => {
    setEditing(null);
    setForm(emptyDepartment);
  };

  const saveDepartment = async (event) => {
    event.preventDefault();
    setError('');
    const payload = {
      department_id: toNumber(form.department_id),
      company_id: toNumber(form.company_id),
      department_name: form.department_name,
      region: form.region,
    };

    try {
      if (editing) {
        await updateDepartment(editing.department_id, payload);
      } else {
        await createDepartment(payload);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to save department.');
    }
  };

  const removeDepartment = async (department) => {
    if (!window.confirm(`Delete ${department.department_name}?`)) return;
    setError('');
    try {
      await deleteDepartment(department.department_id);
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to delete department.');
    }
  };

  const columns = [
    { key: 'department_id', header: 'ID' },
    { key: 'company_name', header: 'Company' },
    { key: 'department_name', header: 'Name' },
    { key: 'region', header: 'Region' },
    {
      key: 'actions',
      header: 'Actions',
      render: (_, row) => (
        <div className="flex justify-end gap-2">
          <Button size="sm" variant="outline" onClick={() => startEdit(row)}>
            Edit
          </Button>
          <Button size="sm" variant="destructive" onClick={() => removeDepartment(row)}>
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
        <h1 className="text-2xl font-semibold text-slate-950">Departments</h1>
        {error && <p className="mt-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
      </div>
      <DepartmentForm editing={editing} form={form} onCancel={resetForm} onChange={onChange} onSubmit={saveDepartment} />
      <DataTable columns={columns} data={departments} emptyMessage="No departments found." />
    </div>
  );
}
