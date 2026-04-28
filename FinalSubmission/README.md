# Token Usage Tracker — Submission Guide

**Application Link:** https://token-tracker-cse3241.vercel.app/

Also available in `2C/Links.txt` and at the top of `1/Final Report.pdf`.

---

## Folder Structure

```
FinalSubmission/
├── 1/                  Final Report PDF
├── 2A/                 schema.sql and seed.sql
├── 2B/                 Sample queries (update, delete, insert, transaction)
├── 2C/                 Application and GitHub links
└── README.md           This file
```

---

## Step 1 — Open the Application

Navigate to: **https://token-tracker-cse3241.vercel.app/**

---

## Step 2 — Open the SQL Console

In the left sidebar, click **SQL Console**.

> The schema has already been applied — do NOT run `schema.sql` inside the console. It contains table creation and index definitions that are applied automatically on server startup.

---

## Step 3 — Populate the Database

1. Open `2A/seed.sql` in a text editor
2. Select all and copy the entire contents
3. Paste into the SQL Console text area
4. Click **Run Query**

The console will execute all INSERT statements and return the total number of rows affected.

---

## Step 4 — Test the Sample Queries

Each file in `2B/` contains one query demonstrating a different SQL operation. To run each one:

1. Open the `.txt` file
2. Copy its contents
3. Paste into the SQL Console
4. Click **Run Query**

| File | Operation | Description |
|---|---|---|
| `query_update.txt` | UPDATE | Changes a personal user's subscription plan |
| `query_delete.txt` | DELETE | Removes a chat history entry and its linked prompt |
| `query_insert.txt` | INSERT | Adds a new prompt and chat history record |
| `query_transaction.txt` | TRANSACTION | Upgrades a user's plan and logs a prompt atomically |

> For `query_transaction.txt`, the console detects the `BEGIN TRANSACTION` and automatically routes it through the transaction endpoint — no extra steps needed.

---

## Notes

- The database resets to empty on each server restart (Render free tier). Re-run `seed.sql` if data disappears.
- The SQL Console blocks DDL commands (`DROP`, `ALTER`, `CREATE`, etc.) by design.
- SELECT queries, INSERT, UPDATE, DELETE, and BEGIN TRANSACTION blocks are all supported.
