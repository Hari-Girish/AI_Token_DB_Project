import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createCompany, deleteCompany, getCompanies, updateCompany } from '../api/companies';

const emptyCompany = {
  company_id: '',
  plan_id: '',
  company_name: '',
  company_address: '',
};

function optionalNumber(value) {
  return value === '' || value === null || value === undefined ? null : Number(value);
}

function CompanyForm({ editing, form, onCancel, onChange, onSubmit }) {
  return (
    <form className="grid gap-4 rounded-lg border border-slate-200 bg-white p-4 shadow-sm" onSubmit={onSubmit}>
      <h2 className="text-base font-semibold text-slate-950">{editing ? 'Edit Company' : 'Add Company'}</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <div className="grid gap-2">
          <Label htmlFor="company_id">Company ID</Label>
          <Input
            disabled={Boolean(editing)}
            id="company_id"
            name="company_id"
            required
            type="number"
            value={form.company_id}
            onChange={onChange}
          />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="plan_id">Plan ID</Label>
          <Input id="plan_id" name="plan_id" type="number" value={form.plan_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="company_name">Company Name</Label>
          <Input id="company_name" name="company_name" required value={form.company_name} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="company_address">Address</Label>
          <Input id="company_address" name="company_address" value={form.company_address} onChange={onChange} />
        </div>
      </div>
      <div className="flex gap-2">
        <Button type="submit">{editing ? 'Save Changes' : 'Add Company'}</Button>
        {editing && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export default function Companies() {
  const [companies, setCompanies] = useState([]);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyCompany);
  const [error, setError] = useState('');

  const load = async () => {
    setCompanies(await getCompanies());
  };

  useEffect(() => {
    load().catch(() => setError('Unable to load companies.'));
  }, []);

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const startEdit = (company) => {
    setEditing(company);
    setForm({
      company_id: company.company_id ?? '',
      plan_id: company.plan_id ?? '',
      company_name: company.company_name ?? '',
      company_address: company.company_address ?? '',
    });
  };

  const resetForm = () => {
    setEditing(null);
    setForm(emptyCompany);
  };

  const saveCompany = async (event) => {
    event.preventDefault();
    setError('');
    const payload = {
      company_id: optionalNumber(form.company_id),
      plan_id: optionalNumber(form.plan_id),
      company_name: form.company_name,
      company_address: form.company_address,
    };

    try {
      if (editing) {
        await updateCompany(editing.company_id, payload);
      } else {
        await createCompany(payload);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to save company.');
    }
  };

  const removeCompany = async (company) => {
    if (!window.confirm(`Delete ${company.company_name}?`)) return;
    setError('');
    try {
      await deleteCompany(company.company_id);
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to delete company.');
    }
  };

  const columns = [
    { key: 'company_id', header: 'ID' },
    { key: 'company_name', header: 'Name' },
    { key: 'plan_name', header: 'Plan' },
    { key: 'company_address', header: 'Address' },
    {
      key: 'actions',
      header: 'Actions',
      render: (_, row) => (
        <div className="flex justify-end gap-2">
          <Button size="sm" variant="outline" onClick={() => startEdit(row)}>
            Edit
          </Button>
          <Button size="sm" variant="destructive" onClick={() => removeCompany(row)}>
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
        <h1 className="text-2xl font-semibold text-slate-950">Companies</h1>
        {error && <p className="mt-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
      </div>
      <CompanyForm editing={editing} form={form} onCancel={resetForm} onChange={onChange} onSubmit={saveCompany} />
      <DataTable columns={columns} data={companies} emptyMessage="No companies found." />
    </div>
  );
}
