import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createModel, deleteModel, getModels, updateModel } from '../api/models';

const toInt = (value) => (value === '' || value == null ? null : Number.parseInt(value, 10));

function ModelForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({
    model_id: initialData?.model_id ?? '',
    vendor_id: initialData?.vendor_id ?? '',
    model_name: initialData?.model_name ?? '',
    context_window: initialData?.context_window ?? '',
  });

  const setField = (key) => (event) => {
    setForm((current) => ({ ...current, [key]: event.target.value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    onSubmit({
      model_id: toInt(form.model_id),
      vendor_id: toInt(form.vendor_id),
      model_name: form.model_name.trim(),
      context_window: toInt(form.context_window),
    });
  };

  return (
    <form className="space-y-3" onSubmit={handleSubmit}>
      {!initialData && (
        <div className="space-y-1">
          <Label htmlFor="model_id">Model ID</Label>
          <Input
            id="model_id"
            type="number"
            value={form.model_id}
            onChange={setField('model_id')}
            required
          />
        </div>
      )}
      <div className="space-y-1">
        <Label htmlFor="model_vendor_id">Vendor ID</Label>
        <Input
          id="model_vendor_id"
          type="number"
          value={form.vendor_id}
          onChange={setField('vendor_id')}
          required
        />
      </div>
      <div className="space-y-1">
        <Label htmlFor="model_name">Model Name</Label>
        <Input id="model_name" value={form.model_name} onChange={setField('model_name')} required />
      </div>
      <div className="space-y-1">
        <Label htmlFor="context_window">Context Window</Label>
        <Input
          id="context_window"
          type="number"
          value={form.context_window}
          onChange={setField('context_window')}
        />
      </div>
      <div className="flex gap-2">
        <Button type="submit">Save</Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  );
}

export default function Models() {
  const [data, setData] = useState([]);
  const [editing, setEditing] = useState(null);
  const [showForm, setShowForm] = useState(false);

  const load = async () => {
    setData(await getModels());
  };

  useEffect(() => {
    load();
  }, []);

  const closeForm = () => {
    setEditing(null);
    setShowForm(false);
  };

  const saveModel = async (payload) => {
    if (editing) {
      await updateModel(editing.model_id, payload);
    } else {
      await createModel(payload);
    }
    await load();
    closeForm();
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Models</h1>
        <Button
          onClick={() => {
            setEditing(null);
            setShowForm(true);
          }}
        >
          Add Model
        </Button>
      </div>

      {showForm && (
        <div className="rounded-md border border-slate-200 bg-white p-4">
          <ModelForm key={editing?.model_id ?? 'new'} initialData={editing} onSubmit={saveModel} onCancel={closeForm} />
        </div>
      )}

      <DataTable
        columns={[
          { key: 'model_id', header: 'ID' },
          { key: 'vendor_name', header: 'Vendor' },
          { key: 'model_name', header: 'Name' },
          { key: 'context_window', header: 'Context Window' },
          {
            key: 'actions',
            header: 'Actions',
            render: (_value, row) => (
              <div className="flex gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => {
                    setEditing(row);
                    setShowForm(true);
                  }}
                >
                  Edit
                </Button>
                <Button
                  size="sm"
                  variant="destructive"
                  onClick={async () => {
                    await deleteModel(row.model_id);
                    await load();
                  }}
                >
                  Delete
                </Button>
              </div>
            ),
          },
        ]}
        data={data}
        emptyMessage="No models found."
      />
    </div>
  );
}
