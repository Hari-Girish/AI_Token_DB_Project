import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { createPlan, deletePlan, getPlans, updatePlan } from '../api/plans';

const toFloat = (value) => (value === '' || value == null ? null : Number.parseFloat(value));
const toInt = (value) => (value === '' || value == null ? null : Number.parseInt(value, 10));

function PlanForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({
    plan_id: initialData?.plan_id ?? '',
    vendor_id: initialData?.vendor_id ?? '',
    plan_name: initialData?.plan_name ?? '',
    max_prompts_per_week: initialData?.max_prompts_per_week ?? '',
    price_per_token: initialData?.price_per_token ?? '',
    discount_percentage: initialData?.discount_percentage ?? '',
  });

  const setField = (key) => (event) => {
    setForm((current) => ({ ...current, [key]: event.target.value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    onSubmit({
      plan_id: toInt(form.plan_id),
      vendor_id: toInt(form.vendor_id),
      plan_name: form.plan_name.trim(),
      max_prompts_per_week: toInt(form.max_prompts_per_week),
      price_per_token: toFloat(form.price_per_token),
      discount_percentage: toFloat(form.discount_percentage),
    });
  };

  return (
    <form className="space-y-3" onSubmit={handleSubmit}>
      {!initialData && (
        <div className="space-y-1">
          <Label htmlFor="plan_id">Plan ID</Label>
          <Input id="plan_id" type="number" value={form.plan_id} onChange={setField('plan_id')} required />
        </div>
      )}
      <div className="space-y-1">
        <Label htmlFor="plan_vendor_id">Vendor ID</Label>
        <Input
          id="plan_vendor_id"
          type="number"
          value={form.vendor_id}
          onChange={setField('vendor_id')}
          required
        />
      </div>
      <div className="space-y-1">
        <Label htmlFor="plan_name">Plan Name</Label>
        <Input id="plan_name" value={form.plan_name} onChange={setField('plan_name')} required />
      </div>
      <div className="space-y-1">
        <Label htmlFor="max_prompts_per_week">Max Prompts/Week</Label>
        <Input
          id="max_prompts_per_week"
          type="number"
          value={form.max_prompts_per_week}
          onChange={setField('max_prompts_per_week')}
        />
      </div>
      <div className="space-y-1">
        <Label htmlFor="price_per_token">Price Per Token</Label>
        <Input
          id="price_per_token"
          type="number"
          step="0.0001"
          value={form.price_per_token}
          onChange={setField('price_per_token')}
        />
      </div>
      <div className="space-y-1">
        <Label htmlFor="discount_percentage">Discount %</Label>
        <Input
          id="discount_percentage"
          type="number"
          step="0.01"
          value={form.discount_percentage}
          onChange={setField('discount_percentage')}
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

export default function Plans() {
  const [data, setData] = useState([]);
  const [editing, setEditing] = useState(null);
  const [showForm, setShowForm] = useState(false);

  const load = async () => {
    setData(await getPlans());
  };

  useEffect(() => {
    load();
  }, []);

  const closeForm = () => {
    setEditing(null);
    setShowForm(false);
  };

  const savePlan = async (payload) => {
    if (editing) {
      await updatePlan(editing.plan_id, payload);
    } else {
      await createPlan(payload);
    }
    await load();
    closeForm();
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Plans</h1>
        <Button
          onClick={() => {
            setEditing(null);
            setShowForm(true);
          }}
        >
          Add Plan
        </Button>
      </div>

      {showForm && (
        <div className="rounded-md border border-slate-200 bg-white p-4">
          <PlanForm key={editing?.plan_id ?? 'new'} initialData={editing} onSubmit={savePlan} onCancel={closeForm} />
        </div>
      )}

      <DataTable
        columns={[
          { key: 'plan_id', header: 'ID' },
          { key: 'vendor_name', header: 'Vendor' },
          { key: 'plan_name', header: 'Name' },
          { key: 'max_prompts_per_week', header: 'Max Prompts/Week' },
          { key: 'price_per_token', header: 'Price/Token' },
          { key: 'discount_percentage', header: 'Discount %' },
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
                    await deletePlan(row.plan_id);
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
        emptyMessage="No plans found."
      />
    </div>
  );
}
