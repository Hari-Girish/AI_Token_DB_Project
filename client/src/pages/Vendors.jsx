import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createVendor, deleteVendor, getVendors, updateVendor } from '../api/vendors';

const toInt = (value) => (value === '' || value == null ? null : Number.parseInt(value, 10));

function VendorForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({
    vendor_id: initialData?.vendor_id ?? '',
    vendor_name: initialData?.vendor_name ?? '',
    vendor_address: initialData?.vendor_address ?? '',
  });

  const setField = (key) => (event) => {
    setForm((current) => ({ ...current, [key]: event.target.value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    onSubmit({
      vendor_id: toInt(form.vendor_id),
      vendor_name: form.vendor_name.trim(),
      vendor_address: form.vendor_address.trim() || null,
    });
  };

  return (
    <form className="space-y-3" onSubmit={handleSubmit}>
      {!initialData && (
        <div className="space-y-1">
          <Label htmlFor="vendor_id">Vendor ID</Label>
          <Input
            id="vendor_id"
            type="number"
            value={form.vendor_id}
            onChange={setField('vendor_id')}
            required
          />
        </div>
      )}
      <div className="space-y-1">
        <Label htmlFor="vendor_name">Vendor Name</Label>
        <Input id="vendor_name" value={form.vendor_name} onChange={setField('vendor_name')} required />
      </div>
      <div className="space-y-1">
        <Label htmlFor="vendor_address">Address</Label>
        <Input id="vendor_address" value={form.vendor_address} onChange={setField('vendor_address')} />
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

export default function Vendors() {
  const [data, setData] = useState([]);
  const [editing, setEditing] = useState(null);
  const [showForm, setShowForm] = useState(false);

  const load = async () => {
    setData(await getVendors());
  };

  useEffect(() => {
    load();
  }, []);

  const closeForm = () => {
    setEditing(null);
    setShowForm(false);
  };

  const saveVendor = async (payload) => {
    if (editing) {
      await updateVendor(editing.vendor_id, payload);
    } else {
      await createVendor(payload);
    }
    await load();
    closeForm();
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Vendors</h1>
        <Button
          onClick={() => {
            setEditing(null);
            setShowForm(true);
          }}
        >
          Add Vendor
        </Button>
      </div>

      {showForm && (
        <div className="rounded-md border border-slate-200 bg-white p-4">
          <VendorForm key={editing?.vendor_id ?? 'new'} initialData={editing} onSubmit={saveVendor} onCancel={closeForm} />
        </div>
      )}

      <DataTable
        columns={[
          { key: 'vendor_id', header: 'ID' },
          { key: 'vendor_name', header: 'Name' },
          { key: 'vendor_address', header: 'Address' },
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
                    await deleteVendor(row.vendor_id);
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
        emptyMessage="No vendors found."
      />
    </div>
  );
}
