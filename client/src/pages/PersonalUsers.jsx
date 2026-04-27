import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  createPersonalUser,
  deletePersonalUser,
  getPersonalUsers,
  updatePersonalUser,
} from '../api/personalUsers';

const emptyPersonalUser = {
  ssn: '',
  chat_history_id: '',
  plan_id: '',
  region: '',
};

function optionalNumber(value) {
  return value === '' || value === null || value === undefined ? null : Number(value);
}

function PersonalUserForm({ editing, form, onCancel, onChange, onSubmit }) {
  return (
    <form className="grid gap-4 rounded-lg border border-slate-200 bg-white p-4 shadow-sm" onSubmit={onSubmit}>
      <h2 className="text-base font-semibold text-slate-950">{editing ? 'Edit Personal User' : 'Add Personal User'}</h2>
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
          <Label htmlFor="chat_history_id">Chat History ID</Label>
          <Input id="chat_history_id" name="chat_history_id" type="number" value={form.chat_history_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="plan_id">Plan ID</Label>
          <Input id="plan_id" name="plan_id" type="number" value={form.plan_id} onChange={onChange} />
        </div>
        <div className="grid gap-2">
          <Label htmlFor="region">Region</Label>
          <Input id="region" name="region" value={form.region} onChange={onChange} />
        </div>
      </div>
      <div className="flex gap-2">
        <Button type="submit">{editing ? 'Save Changes' : 'Add Personal User'}</Button>
        {editing && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export default function PersonalUsers() {
  const [personalUsers, setPersonalUsers] = useState([]);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyPersonalUser);
  const [error, setError] = useState('');

  const load = async () => {
    setPersonalUsers(await getPersonalUsers());
  };

  useEffect(() => {
    load().catch(() => setError('Unable to load personal users.'));
  }, []);

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const startEdit = (personalUser) => {
    setEditing(personalUser);
    setForm({
      ssn: personalUser.ssn ?? '',
      chat_history_id: personalUser.chat_history_id ?? '',
      plan_id: personalUser.plan_id ?? '',
      region: personalUser.region ?? '',
    });
  };

  const resetForm = () => {
    setEditing(null);
    setForm(emptyPersonalUser);
  };

  const savePersonalUser = async (event) => {
    event.preventDefault();
    setError('');
    const payload = {
      ssn: form.ssn,
      chat_history_id: optionalNumber(form.chat_history_id),
      plan_id: optionalNumber(form.plan_id),
      region: form.region,
    };

    try {
      if (editing) {
        await updatePersonalUser(editing.ssn, payload);
      } else {
        await createPersonalUser(payload);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to save personal user.');
    }
  };

  const removePersonalUser = async (personalUser) => {
    if (!window.confirm(`Delete ${personalUser.ssn}?`)) return;
    setError('');
    try {
      await deletePersonalUser(personalUser.ssn);
      await load();
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to delete personal user.');
    }
  };

  const columns = [
    { key: 'ssn', header: 'SSN' },
    { key: 'plan_name', header: 'Plan' },
    { key: 'region', header: 'Region' },
    {
      key: 'actions',
      header: 'Actions',
      render: (_, row) => (
        <div className="flex justify-end gap-2">
          <Button size="sm" variant="outline" onClick={() => startEdit(row)}>
            Edit
          </Button>
          <Button size="sm" variant="destructive" onClick={() => removePersonalUser(row)}>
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
        <h1 className="text-2xl font-semibold text-slate-950">Personal Users</h1>
        {error && <p className="mt-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
      </div>
      <PersonalUserForm editing={editing} form={form} onCancel={resetForm} onChange={onChange} onSubmit={savePersonalUser} />
      <DataTable columns={columns} data={personalUsers} emptyMessage="No personal users found." />
    </div>
  );
}
