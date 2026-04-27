CREATE TABLE IF NOT EXISTS Vendors (
  vendor_id INTEGER PRIMARY KEY,
  vendor_name TEXT NOT NULL,
  vendor_address TEXT
);

CREATE TABLE IF NOT EXISTS Models (
  model_id INTEGER PRIMARY KEY,
  vendor_id INTEGER NOT NULL,
  model_name TEXT NOT NULL,
  context_window INTEGER,
  FOREIGN KEY (vendor_id) REFERENCES Vendors(vendor_id)
);

CREATE TABLE IF NOT EXISTS Plan (
  plan_id INTEGER PRIMARY KEY,
  vendor_id INTEGER NOT NULL,
  max_prompts_per_week INTEGER,
  price_per_token REAL,
  plan_name TEXT NOT NULL,
  discount_percentage REAL,
  FOREIGN KEY (vendor_id) REFERENCES Vendors(vendor_id)
);

CREATE TABLE IF NOT EXISTS Company (
  company_id INTEGER PRIMARY KEY,
  plan_id INTEGER,
  company_address TEXT,
  company_name TEXT NOT NULL,
  FOREIGN KEY (plan_id) REFERENCES Plan(plan_id)
);

CREATE TABLE IF NOT EXISTS Department (
  department_id INTEGER PRIMARY KEY,
  company_id INTEGER NOT NULL,
  region TEXT,
  department_name TEXT NOT NULL,
  FOREIGN KEY (company_id) REFERENCES Company(company_id)
);

CREATE TABLE IF NOT EXISTS Prompt (
  prompt_id INTEGER PRIMARY KEY,
  model_id INTEGER NOT NULL,
  prompt_date TEXT,
  token_usage INTEGER,
  prompt_time TEXT,
  FOREIGN KEY (model_id) REFERENCES Models(model_id)
);

CREATE TABLE IF NOT EXISTS ChatHistory (
  chat_history_id INTEGER PRIMARY KEY,
  prompt_id INTEGER,
  usage_type TEXT,
  FOREIGN KEY (prompt_id) REFERENCES Prompt(prompt_id)
);

CREATE TABLE IF NOT EXISTS PersonalUser (
  ssn TEXT PRIMARY KEY,
  chat_history_id INTEGER,
  plan_id INTEGER,
  region TEXT,
  FOREIGN KEY (chat_history_id) REFERENCES ChatHistory(chat_history_id),
  FOREIGN KEY (plan_id) REFERENCES Plan(plan_id)
);

CREATE TABLE IF NOT EXISTS Employee (
  ssn TEXT PRIMARY KEY,
  department_id INTEGER NOT NULL,
  chat_history_id INTEGER,
  name TEXT NOT NULL,
  FOREIGN KEY (department_id) REFERENCES Department(department_id),
  FOREIGN KEY (chat_history_id) REFERENCES ChatHistory(chat_history_id)
);

CREATE INDEX IF NOT EXISTS index_company_name ON Company(company_name);
CREATE INDEX IF NOT EXISTS index_prompt_date ON Prompt(prompt_date);
CREATE INDEX IF NOT EXISTS index_department_company_id ON Department(company_id);
CREATE INDEX IF NOT EXISTS index_employee_chat_history_id ON Employee(chat_history_id);
