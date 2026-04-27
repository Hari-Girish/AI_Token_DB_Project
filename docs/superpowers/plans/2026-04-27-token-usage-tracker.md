# Token Usage Tracker — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a full-stack CRUD admin app that tracks AI token usage across enterprises and individuals, with a dashboard surfacing four named analytical reports and an admin SQL console for querying the database.

**Architecture:** Monorepo with `client/` (React + Vite + Tailwind + shadcn/ui) and `server/` (Java + Spring Boot + JDBC). SQLite holds the relational schema; DB file is auto-created on server startup with schema + seed through JDBC. JWT auth gates all API routes. Frontend deploys to Vercel, backend deploys to Render.

**Tech Stack:** Java 21, Spring Boot 3, Spring Web, Spring JDBC, SQLite, xerial `sqlite-jdbc`, React 18, Vite 5, Tailwind CSS 3, shadcn/ui, recharts, JWT

**JDBC SQLite Driver:** Use xerial `sqlite-jdbc` from https://github.com/xerial/sqlite-jdbc. The Maven dependency is `org.xerial:sqlite-jdbc`.

---

## File Structure

```
DB_Final_Project/
├── client/
│   ├── src/
│   │   ├── api/                  # axios instance + per-entity fetch helpers
│   │   │   ├── axios.js
│   │   │   ├── auth.js
│   │   │   ├── vendors.js
│   │   │   ├── models.js
│   │   │   ├── plans.js
│   │   │   ├── companies.js
│   │   │   ├── departments.js
│   │   │   ├── employees.js
│   │   │   ├── personalUsers.js
│   │   │   ├── reports.js
│   │   │   └── sql.js
│   │   ├── components/
│   │   │   ├── Layout.jsx         # sidebar + topbar shell
│   │   │   ├── PrivateRoute.jsx
│   │   │   └── DataTable.jsx      # reusable CRUD table
│   │   ├── pages/
│   │   │   ├── Login.jsx
│   │   │   ├── Dashboard.jsx
│   │   │   ├── Companies.jsx
│   │   │   ├── Departments.jsx
│   │   │   ├── Employees.jsx
│   │   │   ├── PersonalUsers.jsx
│   │   │   ├── Vendors.jsx
│   │   │   ├── Models.jsx
│   │   │   ├── Plans.jsx
│   │   │   └── SqlConsole.jsx
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── index.html
│   ├── vite.config.js
│   ├── tailwind.config.js
│   ├── vercel.json                # Vercel deployment config
│   └── package.json
├── server/
│   ├── src/main/java/com/tokentracker/
│   │   ├── TokenTrackerApplication.java
│   │   ├── config/
│   │   │   ├── DatabaseInitializer.java # opens SQLite via JDBC, runs schema+seed on boot
│   │   │   ├── SecurityConfig.java
│   │   │   └── JwtAuthFilter.java
│   │   ├── controller/
│   │   │   ├── AuthController.java
│   │   │   ├── VendorController.java
│   │   │   ├── ModelController.java
│   │   │   ├── PlanController.java
│   │   │   ├── CompanyController.java
│   │   │   ├── DepartmentController.java
│   │   │   ├── EmployeeController.java
│   │   │   ├── PersonalUserController.java
│   │   │   ├── ReportController.java
│   │   │   └── SqlController.java
│   │   └── dao/                  # JDBC PreparedStatement/query helpers
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   ├── schema.sql             # CREATE TABLE statements
│   │   └── seed.sql               # seed inserts, guarded by initializer
│   ├── render.yaml                # Render deployment config
│   └── pom.xml
├── .env.example
└── README.md
```

---

## Task 1: Project Scaffold

**Files:**
- Create: `server/pom.xml`
- Create: `server/src/main/java/com/tokentracker/`
- Create: `server/src/main/resources/`
- Create: `client/` via Vite
- Create: `.env.example`

- [ ] **Step 1: Initialize Java server**

```bash
cd /Users/hari/CodeBases/DB_Final_Project
mkdir -p server client
mkdir -p server/src/main/java/com/tokentracker/{config,controller,dao,dto}
mkdir -p server/src/main/resources
```

- [ ] **Step 2: Write `server/pom.xml`**

Use Spring Boot with JDBC and the xerial SQLite JDBC driver:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.tokentracker</groupId>
  <artifactId>token-tracker-api</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <packaging>jar</packaging>

  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.5</version>
    <relativePath/>
  </parent>

  <properties>
    <java.version>21</java.version>
  </properties>

  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-jdbc</artifactId>
    </dependency>
    <dependency>
      <groupId>org.xerial</groupId>
      <artifactId>sqlite-jdbc</artifactId>
      <version>3.51.1.0</version>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-api</artifactId>
      <version>0.12.5</version>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-impl</artifactId>
      <version>0.12.5</version>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-jackson</artifactId>
      <version>0.12.5</version>
      <scope>runtime</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

- [ ] **Step 3: Initialize client**

```bash
cd /Users/hari/CodeBases/DB_Final_Project/client
npm create vite@latest . -- --template react
npm install
npm install axios react-router-dom recharts
npx shadcn@latest init
# When prompted: TypeScript=No, style=Default, base color=Slate, CSS variables=Yes
npx shadcn@latest add button input label card table dialog form select badge
```

- [ ] **Step 4: Create `.env.example` at repo root**

```
JWT_SECRET=supersecretkey
PORT=3001
VITE_API_URL=http://localhost:3001/api
SQLITE_DB_PATH=server/data/database.db
```

Copy to `.env` and fill in `JWT_SECRET` with any long random string.

- [ ] **Step 5: Add `server/src/main/resources/application.properties`**

```properties
server.port=${PORT:3001}
app.jwt.secret=${JWT_SECRET:supersecretkey}
app.client-origin=${CLIENT_ORIGIN:http://localhost:5173}
app.sqlite.path=${SQLITE_DB_PATH:server/data/database.db}
```

- [ ] **Step 6: Add `client/vite.config.js` with proxy**

```js
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@': path.resolve(__dirname, './src') },
  },
  server: {
    proxy: {
      '/api': 'http://localhost:3001',
    },
  },
});
```

- [ ] **Step 7: Commit**

```bash
cd /Users/hari/CodeBases/DB_Final_Project
git init
git add .
git commit -m "feat: scaffold monorepo — server (Spring JDBC SQLite) + client (Vite React)"
```

---

## Task 2: SQLite Database Setup With JDBC (Schema + Auto-Seed on Boot)

**Files:**
- Create: `server/src/main/resources/schema.sql`
- Create: `server/src/main/resources/seed.sql`
- Create: `server/src/main/java/com/tokentracker/config/DatabaseInitializer.java`

- [ ] **Step 1: Write `server/src/main/resources/schema.sql`**

```sql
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
```

- [ ] **Step 2: Write `server/src/main/resources/seed.sql`**

```sql
INSERT INTO Vendors VALUES
  (1,'OpenAI','3180 18th St, San Francisco, CA'),
  (2,'Anthropic','548 Market St, San Francisco, CA'),
  (3,'Google DeepMind','1600 Amphitheatre Pkwy, Mountain View, CA');

INSERT INTO Models VALUES
  (1,1,'gpt-4o',128000),
  (2,1,'gpt-3.5-turbo',16385),
  (3,2,'claude-3-opus',200000),
  (4,2,'claude-3-sonnet',200000),
  (5,3,'gemini-1.5-pro',1000000);

INSERT INTO Plan VALUES
  (1,1,1000,0.0030,'OpenAI Enterprise',10.00),
  (2,2,2000,0.0015,'Anthropic Business',15.00),
  (3,3,500,0.0010,'Google Standard',5.00),
  (4,1,200,0.0050,'OpenAI Personal',0.00);

INSERT INTO Company VALUES
  (1,1,'100 Analytics Blvd, Austin, TX','Northwind Analytics'),
  (2,2,'55 Media Lane, Los Angeles, CA','Lighthouse Media'),
  (3,1,'200 Retail Rd, Chicago, IL','Summit Retail Group'),
  (4,2,'1 Hacker Way, Menlo Park, CA','Meta'),
  (5,1,'2788 San Tomas Expy, Santa Clara, CA','NVIDIA'),
  (6,3,'1 Apple Park Way, Cupertino, CA','Apple');

INSERT INTO Department VALUES
  (1,1,'South','Engineering'),
  (2,1,'South','Sales'),
  (3,2,'West','Marketing'),
  (4,2,'West','Product'),
  (5,3,'Midwest','Operations'),
  (6,3,'South','Sales'),
  (7,4,'West','HR'),
  (8,5,'West','Research'),
  (9,6,'East','Engineering'),
  (10,6,'Japan','Sales'),
  (11,6,'Japan','Operations');

INSERT INTO Prompt VALUES
  (1,1,'2026-01-15',500,'09:00:00'),(2,1,'2026-01-20',800,'10:30:00'),
  (3,2,'2026-02-10',300,'14:00:00'),(4,3,'2026-03-05',1200,'11:00:00'),
  (5,3,'2026-03-12',950,'16:00:00'),(6,4,'2026-01-08',425,'08:30:00'),
  (7,1,'2026-02-14',600,'13:00:00'),(8,2,'2026-03-20',450,'15:30:00'),
  (9,5,'2026-01-22',2000,'09:45:00'),(10,1,'2026-02-28',1800,'12:00:00'),
  (11,3,'2026-03-15',900,'10:00:00'),(12,4,'2026-01-30',700,'17:00:00'),
  (13,1,'2026-02-05',3200,'08:00:00'),(14,2,'2026-03-18',1500,'11:30:00'),
  (15,5,'2026-01-10',2500,'14:30:00');

INSERT INTO ChatHistory VALUES
  (1,1,'work'),(2,2,'work'),(3,3,'work'),(4,4,'work'),(5,5,'work'),
  (6,6,'work'),(7,7,'work'),(8,8,'work'),(9,9,'work'),(10,10,'work'),
  (11,11,'work'),(12,12,'work'),(13,13,'personal'),(14,14,'personal'),(15,15,'personal');

INSERT INTO Employee VALUES
  ('111-11-1111',2,1,'Alex Moore'),('222-22-2222',2,2,'Sam Rivera'),
  ('333-33-3333',3,3,'Jordan Blake'),('444-44-4444',4,4,'Taylor Chen'),
  ('555-55-5555',5,5,'Morgan Lee'),('666-66-6666',7,6,'Jack Williams'),
  ('777-77-7777',8,7,'Logan Patel'),('888-88-8888',8,8,'Casey Kim'),
  ('999-99-9999',9,9,'Riley Johnson'),('100-10-0100',10,10,'Avery Smith'),
  ('101-10-0101',11,11,'Drew Tanaka'),('102-10-0102',1,12,'Chris Nguyen');

INSERT INTO PersonalUser VALUES
  ('200-20-0200',13,4,'West'),
  ('201-20-0201',14,4,'East'),
  ('202-20-0202',15,3,'Japan');
```

- [ ] **Step 3: Write `DatabaseInitializer.java`**

Use `org.sqlite.JDBC` through `DriverManager` or Spring's `DriverManagerDataSource`. Execute `PRAGMA foreign_keys = ON`, run `schema.sql`, query `SELECT COUNT(*) FROM Vendors`, and run `seed.sql` only when the count is zero.

- [ ] **Step 4: Configure the JDBC DataSource**

Create a Spring bean equivalent to:

```java
String dbPath = sqlitePathFromProperties;
String jdbcUrl = "jdbc:sqlite:" + dbPath;
DriverManagerDataSource dataSource = new DriverManagerDataSource();
dataSource.setDriverClassName("org.sqlite.JDBC");
dataSource.setUrl(jdbcUrl);
return dataSource;
```

- [ ] **Step 5: Add generated SQLite files to `.gitignore`**

```bash
echo "server/data/" >> .gitignore
echo "node_modules/" >> .gitignore
echo ".env" >> .gitignore
echo "server/target/" >> .gitignore
```

- [ ] **Step 6: Test DB initializes**

```bash
cd server && mvn spring-boot:run
```

Expected: application starts on port 3001, creates `server/data/database.db`, runs schema, and seeds once. Run a second time; `DatabaseInitializer` should detect existing vendors and skip seed data.

- [ ] **Step 7: Commit**

```bash
git add server/src/main/resources/ server/src/main/java/com/tokentracker/config/ .gitignore
git commit -m "feat: SQLite schema and auto-seed on boot via JDBC"
```

---

## Task 3: Spring Boot App Entry + Auth Route

**Files:**
- Create: `server/src/main/java/com/tokentracker/TokenTrackerApplication.java`
- Create: `server/src/main/java/com/tokentracker/config/SecurityConfig.java`
- Create: `server/src/main/java/com/tokentracker/config/JwtAuthFilter.java`
- Create: `server/src/main/java/com/tokentracker/controller/AuthController.java`

- [ ] **Step 1: Write `TokenTrackerApplication.java`**

```java
package com.tokentracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TokenTrackerApplication {
  public static void main(String[] args) {
    SpringApplication.run(TokenTrackerApplication.class, args);
  }
}
```

- [ ] **Step 2: Write auth and CORS config**

Implement `SecurityConfig` so `/api/auth/login` is public, every other `/api/**` route requires a Bearer JWT, CORS allows `${app.client-origin}`, and CSRF is disabled for the JSON API.

- [ ] **Step 3: Write `AuthController.java`**

Expose `POST /api/auth/login`. Keep the initial hardcoded admin credentials `admin@gmail.com` / `admin123`, return `401` on invalid credentials, and return `{ "token": "..." }` with an 8-hour JWT on success.

- [ ] **Step 4: Start server and test login**

```bash
cd server && mvn spring-boot:run
```

```bash
curl -X POST http://localhost:3001/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin@gmail.com","password":"admin123"}'
```

Expected: `{"token":"eyJ..."}`

- [ ] **Step 5: Commit**

```bash
git add server/src/main/java/com/tokentracker/
git commit -m "feat: Spring Boot app with JWT auth and login route"
```

---

## Task 4: JDBC CRUD Controllers — Vendors, Models, Plans

**Files:**
- Create: `server/src/main/java/com/tokentracker/controller/VendorController.java`
- Create: `server/src/main/java/com/tokentracker/controller/ModelController.java`
- Create: `server/src/main/java/com/tokentracker/controller/PlanController.java`
- Create DAO helpers as needed under `server/src/main/java/com/tokentracker/dao/`

Use Spring `JdbcTemplate` or plain JDBC `PreparedStatement`. All write paths must use parameterized SQL statements.

- [ ] **Step 1: Implement Vendors endpoints**

- `GET /api/vendors`
- `GET /api/vendors/{id}`
- `POST /api/vendors`
- `PUT /api/vendors/{id}`
- `DELETE /api/vendors/{id}`

- [ ] **Step 2: Implement Models endpoints**

- `GET /api/models` joins `Vendors` to include `vendor_name`
- `GET /api/models/{id}`
- `POST /api/models`
- `PUT /api/models/{id}`
- `DELETE /api/models/{id}`

- [ ] **Step 3: Implement Plans endpoints**

- `GET /api/plans` joins `Vendors` to include `vendor_name`
- `GET /api/plans/{id}`
- `POST /api/plans`
- `PUT /api/plans/{id}`
- `DELETE /api/plans/{id}`

- [ ] **Step 4: Test with curl**

```bash
TOKEN=$(curl -s -X POST http://localhost:3001/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin@gmail.com","password":"admin123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

curl http://localhost:3001/api/vendors -H "Authorization: Bearer $TOKEN"
```

Expected: JSON array of 3 vendors.

- [ ] **Step 5: Commit**

```bash
git add server/src/main/java/com/tokentracker/controller/ server/src/main/java/com/tokentracker/dao/
git commit -m "feat: JDBC CRUD controllers for Vendors, Models, Plans"
```

---

## Task 5: JDBC CRUD Controllers — Companies, Departments

**Files:**
- Create: `server/src/main/java/com/tokentracker/controller/CompanyController.java`
- Create: `server/src/main/java/com/tokentracker/controller/DepartmentController.java`

- [ ] **Step 1: Implement Companies endpoints**

- `GET /api/companies` joins `Plan` to include `plan_name`
- `GET /api/companies/{id}`
- `POST /api/companies`
- `PUT /api/companies/{id}`
- `DELETE /api/companies/{id}`

- [ ] **Step 2: Implement atomic onboard transaction**

Expose `POST /api/companies/onboard`. Use JDBC transaction boundaries:

```java
Connection conn = dataSource.getConnection();
try {
  conn.setAutoCommit(false);
  // INSERT Plan
  // INSERT Company
  // INSERT Department
  conn.commit();
} catch (SQLException ex) {
  conn.rollback();
  throw ex;
} finally {
  conn.setAutoCommit(true);
  conn.close();
}
```

- [ ] **Step 3: Implement Departments endpoints**

- `GET /api/departments` joins `Company` to include `company_name`
- `GET /api/departments/{id}`
- `POST /api/departments`
- `PUT /api/departments/{id}`
- `DELETE /api/departments/{id}`

- [ ] **Step 4: Commit**

```bash
git add server/src/main/java/com/tokentracker/controller/ server/src/main/java/com/tokentracker/dao/
git commit -m "feat: JDBC CRUD controllers for Company and Department"
```

---

## Task 6: JDBC CRUD Controllers — Employees, PersonalUsers

**Files:**
- Create: `server/src/main/java/com/tokentracker/controller/EmployeeController.java`
- Create: `server/src/main/java/com/tokentracker/controller/PersonalUserController.java`

- [ ] **Step 1: Implement Employees endpoints**

- `GET /api/employees` joins `Department` and `Company`
- `GET /api/employees/{ssn}`
- `POST /api/employees`
- `PUT /api/employees/{ssn}`
- `DELETE /api/employees/{ssn}`

- [ ] **Step 2: Implement atomic prompt-log transaction**

Expose `POST /api/employees/log-prompt`. Use one JDBC transaction to insert into `Prompt` and `ChatHistory`; rollback if either insert fails.

- [ ] **Step 3: Implement PersonalUsers endpoints**

- `GET /api/personal-users` joins `Plan` to include `plan_name`
- `GET /api/personal-users/{ssn}`
- `POST /api/personal-users`
- `PUT /api/personal-users/{ssn}`
- `DELETE /api/personal-users/{ssn}`

- [ ] **Step 4: Commit**

```bash
git add server/src/main/java/com/tokentracker/controller/ server/src/main/java/com/tokentracker/dao/
git commit -m "feat: JDBC CRUD controllers for Employee and PersonalUser"
```

---

## Task 7: JDBC Dashboard Report Controller

**Files:**
- Create: `server/src/main/java/com/tokentracker/controller/ReportController.java`

- [ ] **Step 1: Implement report endpoints with JDBC**

- `GET /api/reports/employee-spend`
- `GET /api/reports/top-employee`
- `GET /api/reports/department-tokens`
- `GET /api/reports/top-model`
- `GET /api/reports/summary`

Keep the SQL from the project report, but execute it with JDBC parameters through `PreparedStatement` or `JdbcTemplate.query(...)`.

- [ ] **Step 2: Test all four report queries**

```bash
curl "http://localhost:3001/api/reports/employee-spend?name=Alex+Moore&department=Sales&company=Lighthouse+Media" \
  -H "Authorization: Bearer $TOKEN"
# Expected: {"total_tokens":425}

curl "http://localhost:3001/api/reports/top-employee?company=Northwind+Analytics&start=2026-01-01&end=2026-12-31" \
  -H "Authorization: Bearer $TOKEN"
# Expected: {"name":"Logan Patel","total_tokens":...}

curl "http://localhost:3001/api/reports/summary" -H "Authorization: Bearer $TOKEN"
# Expected: {"companies":6,"employees":12,"total_tokens":...,"vendors":3}
```

- [ ] **Step 3: Commit**

```bash
git add server/src/main/java/com/tokentracker/controller/ReportController.java
git commit -m "feat: JDBC report endpoints matching dashboard queries"
```

---

## Task 7A: Read-Only SQL Query API

**Files:**
- Create: `server/src/main/java/com/tokentracker/controller/SqlController.java`
- Create DTOs as needed under `server/src/main/java/com/tokentracker/dto/`

- [ ] **Step 1: Implement `POST /api/sql/query`**

Request body:
```json
{ "sql": "SELECT * FROM Vendors ORDER BY vendor_id" }
```

Response body:
```json
{
  "columns": ["vendor_id", "vendor_name", "vendor_address"],
  "rows": [
    { "vendor_id": 1, "vendor_name": "OpenAI", "vendor_address": "3180 18th St, San Francisco, CA" }
  ],
  "rowCount": 1
}
```

Implementation requirements:
- Accept only one SQL statement.
- Allow only read-only statements starting with `SELECT`, `WITH`, or `EXPLAIN`, case-insensitive after trimming comments/whitespace.
- Reject `INSERT`, `UPDATE`, `DELETE`, `DROP`, `ALTER`, `CREATE`, `REPLACE`, `ATTACH`, `DETACH`, `PRAGMA`, and multi-statement input.
- Execute through JDBC `PreparedStatement` or `Statement` on a read-only connection.
- Return `400` with `{ "error": "..." }` for rejected or invalid SQL.
- Limit returned rows to 500. If the query does not include a limit, either append `LIMIT 500` safely to eligible `SELECT` statements or stop reading after 500 rows and report that cap in the response.

- [ ] **Step 2: Test SQL query endpoint**

```bash
TOKEN=$(curl -s -X POST http://localhost:3001/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin@gmail.com","password":"admin123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

curl -X POST http://localhost:3001/api/sql/query \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"sql":"SELECT vendor_id, vendor_name FROM Vendors ORDER BY vendor_id"}'
# Expected: columns + rows for the 3 seeded vendors

curl -X POST http://localhost:3001/api/sql/query \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"sql":"DELETE FROM Vendors"}'
# Expected: 400 error, no data changed
```

- [ ] **Step 3: Commit**

```bash
git add server/src/main/java/com/tokentracker/controller/SqlController.java server/src/main/java/com/tokentracker/dto/
git commit -m "feat: read-only SQL query endpoint"
```

---

## Task 8: React App Shell + Auth

**Files:**
- Create: `client/src/api/axios.js`
- Create: `client/src/api/auth.js`
- Create: `client/src/pages/Login.jsx`
- Create: `client/src/components/PrivateRoute.jsx`
- Create: `client/src/App.jsx`
- Modify: `client/src/main.jsx`

- [ ] **Step 1: Write `client/src/api/axios.js`**

```js
import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

export default api;
```

- [ ] **Step 2: Write `client/src/api/auth.js`**

```js
import api from './axios';
export const login = (username, password) =>
  api.post('/auth/login', { username, password });
```

- [ ] **Step 3: Write `client/src/pages/Login.jsx`**

```jsx
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { login } from '../api/auth';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';

export default function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      const { data } = await login(username, password);
      localStorage.setItem('token', data.token);
      navigate('/dashboard');
    } catch {
      setError('Invalid credentials');
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50">
      <Card className="w-80">
        <CardHeader><CardTitle>Token Tracker</CardTitle></CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div><Label>Username</Label><Input value={username} onChange={e => setUsername(e.target.value)} /></div>
            <div><Label>Password</Label><Input type="password" value={password} onChange={e => setPassword(e.target.value)} /></div>
            {error && <p className="text-red-500 text-sm">{error}</p>}
            <Button type="submit" className="w-full">Login</Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
```

- [ ] **Step 4: Write `client/src/components/PrivateRoute.jsx`**

```jsx
import { Navigate } from 'react-router-dom';
export default function PrivateRoute({ children }) {
  return localStorage.getItem('token') ? children : <Navigate to="/login" replace />;
}
```

- [ ] **Step 5: Write `client/src/App.jsx`**

```jsx
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import PrivateRoute from './components/PrivateRoute';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import Companies from './pages/Companies';
import Departments from './pages/Departments';
import Employees from './pages/Employees';
import PersonalUsers from './pages/PersonalUsers';
import Vendors from './pages/Vendors';
import Models from './pages/Models';
import Plans from './pages/Plans';
import SqlConsole from './pages/SqlConsole';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={<PrivateRoute><Layout /></PrivateRoute>}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<Dashboard />} />
          <Route path="companies" element={<Companies />} />
          <Route path="departments" element={<Departments />} />
          <Route path="employees" element={<Employees />} />
          <Route path="personal-users" element={<PersonalUsers />} />
          <Route path="vendors" element={<Vendors />} />
          <Route path="models" element={<Models />} />
          <Route path="plans" element={<Plans />} />
          <Route path="sql" element={<SqlConsole />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
```

- [ ] **Step 6: Write `client/src/main.jsx`**

```jsx
import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './index.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode><App /></React.StrictMode>
);
```

- [ ] **Step 7: Test login flow**

```bash
cd client && npm run dev
```

Open `http://localhost:5173/login`. Enter `admin@gmail.com`/`admin123`. Should redirect to `/dashboard`.

- [ ] **Step 8: Commit**

```bash
git add client/src/
git commit -m "feat: React app shell with JWT auth, routing, login page"
```

---

## Task 9: Layout Component (Dark Theme)

**Files:**
- Create: `client/src/components/Layout.jsx`
- Modify: `client/src/index.css`

- [ ] **Step 1: Set global dark background in `client/src/index.css`**

Replace the file contents with:
```css
@tailwind base;
@tailwind components;
@tailwind utilities;

body {
  background-color: #0d1117;
  color: #e6edf3;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
}

::-webkit-scrollbar { width: 6px; }
::-webkit-scrollbar-track { background: #161b22; }
::-webkit-scrollbar-thumb { background: #30363d; border-radius: 3px; }
```

- [ ] **Step 2: Write `client/src/components/Layout.jsx`**

```jsx
import { Outlet, NavLink, useNavigate } from 'react-router-dom';

const navItems = [
  { to: '/dashboard', label: 'Dashboard' },
  { to: '/companies', label: 'Companies' },
  { to: '/departments', label: 'Departments' },
  { to: '/employees', label: 'Employees' },
  { to: '/personal-users', label: 'Personal Users' },
  { to: '/vendors', label: 'Vendors' },
  { to: '/models', label: 'Models' },
  { to: '/plans', label: 'Plans' },
  { to: '/sql', label: 'SQL Console' },
];

export default function Layout() {
  const navigate = useNavigate();
  const logout = () => { localStorage.removeItem('token'); navigate('/login'); };

  return (
    <div className="flex h-screen" style={{ background: '#0d1117' }}>
      <aside className="w-56 flex flex-col border-r" style={{ background: '#161b22', borderColor: '#30363d' }}>
        <div className="p-4 border-b" style={{ borderColor: '#30363d' }}>
          <div className="flex items-center gap-2">
            <div className="w-7 h-7 rounded bg-blue-600 flex items-center justify-center text-white text-xs font-bold">T</div>
            <div>
              <p className="font-semibold text-white text-sm">Token Tracker</p>
              <p className="text-xs" style={{ color: '#8b949e' }}>Admin Console</p>
            </div>
          </div>
        </div>
        <nav className="flex-1 p-2 space-y-0.5 mt-1">
          {navItems.map(({ to, label }) => (
            <NavLink key={to} to={to}
              className={({ isActive }) =>
                `block px-3 py-2 rounded-md text-sm transition-colors ${
                  isActive
                    ? 'bg-blue-600 text-white font-medium'
                    : 'hover:bg-white/5 hover:text-white'
                }`
              }
              style={({ isActive }) => isActive ? {} : { color: '#8b949e' }}
            >
              {label}
            </NavLink>
          ))}
        </nav>
        <button onClick={logout}
          className="p-4 text-sm text-left border-t transition-colors hover:text-red-400"
          style={{ color: '#8b949e', borderColor: '#30363d' }}>
          Logout
        </button>
      </aside>
      <main className="flex-1 overflow-auto p-6" style={{ background: '#0d1117' }}>
        <Outlet />
      </main>
    </div>
  );
}
```

- [ ] **Step 3: Commit**

```bash
git add client/src/components/Layout.jsx client/src/index.css
git commit -m "feat: dark theme sidebar layout — #0d1117 bg, blue active state, dark scrollbar"
```

---

## Task 10: Reusable DataTable Component

**Files:**
- Create: `client/src/components/DataTable.jsx`

- [ ] **Step 1: Write `client/src/components/DataTable.jsx`**

```jsx
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';

export default function DataTable({ title, columns, data, onAdd, onEdit, onDelete, renderForm }) {
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(null);

  const handleOpen = (row = null) => { setEditing(row); setOpen(true); };
  const handleClose = () => { setEditing(null); setOpen(false); };

  const handleSubmit = async (formData) => {
    editing ? await onEdit(editing, formData) : await onAdd(formData);
    handleClose();
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-4">
        <h1 className="text-xl font-semibold text-white">{title}</h1>
        <Dialog open={open} onOpenChange={setOpen}>
          <DialogTrigger asChild>
            <Button onClick={() => handleOpen()}>+ Add</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader><DialogTitle>{editing ? 'Edit' : 'Add'} {title}</DialogTitle></DialogHeader>
            {renderForm({ initialData: editing, onSubmit: handleSubmit, onCancel: handleClose })}
          </DialogContent>
        </Dialog>
      </div>
      <div className="rounded-lg overflow-x-auto" style={{ background: '#161b22', border: '1px solid #30363d' }}>
        <table className="w-full text-sm">
          <thead style={{ borderBottom: '1px solid #30363d' }}>
            <tr>
              {columns.map(col => (
                <th key={col.key} className="text-left px-4 py-3 font-medium text-xs uppercase tracking-wider"
                  style={{ color: '#8b949e' }}>{col.label}</th>
              ))}
              <th className="px-4 py-3 text-xs uppercase tracking-wider" style={{ color: '#8b949e' }}>Actions</th>
            </tr>
          </thead>
          <tbody>
            {data.map((row, i) => (
              <tr key={i} className="transition-colors hover:bg-white/5" style={{ borderBottom: '1px solid #21262d' }}>
                {columns.map(col => <td key={col.key} className="px-4 py-3" style={{ color: '#e6edf3' }}>{row[col.key]}</td>)}
                <td className="px-4 py-3 space-x-2">
                  <Button size="sm" variant="outline" onClick={() => handleOpen(row)}
                    style={{ borderColor: '#30363d', color: '#e6edf3', background: 'transparent' }}>Edit</Button>
                  <Button size="sm" variant="destructive" onClick={() => onDelete(row)}>Delete</Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {data.length === 0 && <p className="text-center py-8" style={{ color: '#8b949e' }}>No records</p>}
      </div>
    </div>
  );
}
```

- [ ] **Step 2: Commit**

```bash
git add client/src/components/DataTable.jsx
git commit -m "feat: reusable DataTable with add/edit/delete dialogs"
```

---

## Task 11: Client API Helpers

**Files:** `client/src/api/vendors.js`, `models.js`, `plans.js`, `companies.js`, `departments.js`, `employees.js`, `personalUsers.js`, `reports.js`, `sql.js`

- [ ] **Step 1: Write all API helpers**

`client/src/api/vendors.js`:
```js
import api from './axios';
export const getVendors = () => api.get('/vendors').then(r => r.data);
export const createVendor = (d) => api.post('/vendors', d);
export const updateVendor = (id, d) => api.put(`/vendors/${id}`, d);
export const deleteVendor = (id) => api.delete(`/vendors/${id}`);
```

`client/src/api/models.js`:
```js
import api from './axios';
export const getModels = () => api.get('/models').then(r => r.data);
export const createModel = (d) => api.post('/models', d);
export const updateModel = (id, d) => api.put(`/models/${id}`, d);
export const deleteModel = (id) => api.delete(`/models/${id}`);
```

`client/src/api/plans.js`:
```js
import api from './axios';
export const getPlans = () => api.get('/plans').then(r => r.data);
export const createPlan = (d) => api.post('/plans', d);
export const updatePlan = (id, d) => api.put(`/plans/${id}`, d);
export const deletePlan = (id) => api.delete(`/plans/${id}`);
```

`client/src/api/companies.js`:
```js
import api from './axios';
export const getCompanies = () => api.get('/companies').then(r => r.data);
export const createCompany = (d) => api.post('/companies', d);
export const onboardCompany = (d) => api.post('/companies/onboard', d);
export const updateCompany = (id, d) => api.put(`/companies/${id}`, d);
export const deleteCompany = (id) => api.delete(`/companies/${id}`);
```

`client/src/api/departments.js`:
```js
import api from './axios';
export const getDepartments = () => api.get('/departments').then(r => r.data);
export const createDepartment = (d) => api.post('/departments', d);
export const updateDepartment = (id, d) => api.put(`/departments/${id}`, d);
export const deleteDepartment = (id) => api.delete(`/departments/${id}`);
```

`client/src/api/employees.js`:
```js
import api from './axios';
export const getEmployees = () => api.get('/employees').then(r => r.data);
export const createEmployee = (d) => api.post('/employees', d);
export const logPrompt = (d) => api.post('/employees/log-prompt', d);
export const updateEmployee = (ssn, d) => api.put(`/employees/${ssn}`, d);
export const deleteEmployee = (ssn) => api.delete(`/employees/${ssn}`);
```

`client/src/api/personalUsers.js`:
```js
import api from './axios';
export const getPersonalUsers = () => api.get('/personal-users').then(r => r.data);
export const createPersonalUser = (d) => api.post('/personal-users', d);
export const updatePersonalUser = (ssn, d) => api.put(`/personal-users/${ssn}`, d);
export const deletePersonalUser = (ssn) => api.delete(`/personal-users/${ssn}`);
```

`client/src/api/reports.js`:
```js
import api from './axios';
export const getSummary = () => api.get('/reports/summary').then(r => r.data);
export const getEmployeeSpend = (params) => api.get('/reports/employee-spend', { params }).then(r => r.data);
export const getTopEmployee = (params) => api.get('/reports/top-employee', { params }).then(r => r.data);
export const getDepartmentTokens = (params) => api.get('/reports/department-tokens', { params }).then(r => r.data);
export const getTopModel = (params) => api.get('/reports/top-model', { params }).then(r => r.data);
export const getVendorDistribution = () => api.get('/reports/vendor-distribution').then(r => r.data);
export const getModelLeaderboard = () => api.get('/reports/model-leaderboard').then(r => r.data);
```

`client/src/api/sql.js`:
```js
import api from './axios';
export const runSqlQuery = (sql) => api.post('/sql/query', { sql }).then(r => r.data);
```

- [ ] **Step 2: Commit**

```bash
git add client/src/api/
git commit -m "feat: client-side API helpers for all entities and reports"
```

---

## Task 12: Dashboard Page (Dark Theme)

Also requires two new backend report endpoints added to the reports route/controller before this task runs:
- `GET /api/reports/vendor-distribution` → `[{ vendor_name, total_tokens, percentage }]`
- `GET /api/reports/model-leaderboard` → `[{ rank, model_name, vendor_name, total_tokens }]` (top 5)

Add these queries to the existing reports route file (Node) or ReportController (Spring):

**vendor-distribution SQL:**
```sql
SELECT v.vendor_name,
       SUM(p.token_usage) AS total_tokens,
       ROUND(SUM(p.token_usage) * 100.0 / (SELECT SUM(token_usage) FROM Prompt), 1) AS percentage
FROM Prompt p
JOIN Models m ON p.model_id = m.model_id
JOIN Vendors v ON m.vendor_id = v.vendor_id
GROUP BY v.vendor_id, v.vendor_name
ORDER BY total_tokens DESC
```

**model-leaderboard SQL:**
```sql
SELECT ROW_NUMBER() OVER (ORDER BY SUM(p.token_usage) DESC) AS rank,
       m.model_name, v.vendor_name, SUM(p.token_usage) AS total_tokens
FROM Prompt p
JOIN Models m ON p.model_id = m.model_id
JOIN Vendors v ON m.vendor_id = v.vendor_id
GROUP BY m.model_id, m.model_name, v.vendor_name
ORDER BY total_tokens DESC
LIMIT 5
```

Note: SQLite supports `ROW_NUMBER() OVER` from version 3.25+. xerial sqlite-jdbc bundles a recent SQLite version so this works.

**Files:**
- Create: `client/src/pages/Dashboard.jsx`

- [ ] **Step 1: Install recharts PieChart (already in recharts, no extra install)**

recharts includes `PieChart`, `Pie`, `Cell` — no additional install needed.

- [ ] **Step 2: Write `client/src/pages/Dashboard.jsx`**

Full dark-theme dashboard matching the AI Analytics Dash reference screenshots. Layout:
- Row 1: 4 stat cards (Companies, Employees, Total Tokens, Vendors)
- Row 2: Department bar chart (left 60%) + Vendor donut chart (right 40%)
- Row 3: Model Performance Leaderboard (left 60%) + Query panel (right 40%)
- Row 4: Four analytical query widgets (the 4 named SQL reports)

```jsx
import { useEffect, useState } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell, Legend,
} from 'recharts';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import {
  getSummary, getEmployeeSpend, getTopEmployee,
  getDepartmentTokens, getTopModel,
  getVendorDistribution, getModelLeaderboard,
} from '../api/reports';

const CARD_STYLE = { background: '#161b22', border: '1px solid #30363d', borderRadius: '10px' };
const VENDOR_COLORS = ['#3b82f6', '#8b5cf6', '#10b981', '#f59e0b'];

function StatCard({ label, value, sub }) {
  return (
    <div className="p-5" style={CARD_STYLE}>
      <p className="text-xs uppercase tracking-wider mb-2" style={{ color: '#8b949e' }}>{label}</p>
      <p className="text-3xl font-bold text-white">{value ?? '—'}</p>
      {sub && <p className="text-xs mt-1 text-green-400">{sub}</p>}
    </div>
  );
}

function DarkInput({ value, onChange, placeholder }) {
  return (
    <input
      className="w-full px-3 py-1.5 rounded-md text-sm outline-none"
      style={{ background: '#0d1117', border: '1px solid #30363d', color: '#e6edf3' }}
      value={value} onChange={onChange} placeholder={placeholder}
    />
  );
}

function QueryCard({ title, children }) {
  return (
    <div className="p-4 space-y-3" style={CARD_STYLE}>
      <p className="text-sm font-semibold text-white">{title}</p>
      {children}
    </div>
  );
}

export default function Dashboard() {
  const [summary, setSummary] = useState({});
  const [deptData, setDeptData] = useState([]);
  const [vendorData, setVendorData] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);

  // Query param state
  const [spendP, setSpendP] = useState({ name: 'Alex Moore', department: 'Sales', company: 'Lighthouse Media' });
  const [spendR, setSpendR] = useState(null);
  const [topEmpP, setTopEmpP] = useState({ company: 'Northwind Analytics', start: '2026-01-01', end: '2026-12-31' });
  const [topEmpR, setTopEmpR] = useState(null);
  const [deptP, setDeptP] = useState({ company: 'Apple', region: 'Japan', start: '2026-01-01', end: '2026-03-31' });
  const [deptR, setDeptR] = useState([]);
  const [modelP, setModelP] = useState({ company: 'Meta' });
  const [modelR, setModelR] = useState(null);

  useEffect(() => {
    getSummary().then(setSummary);
    getVendorDistribution().then(setVendorData);
    getModelLeaderboard().then(setLeaderboard);
    // Pre-load dept chart with Apple Japan data
    getDepartmentTokens({ company: 'Apple', region: 'Japan', start: '2026-01-01', end: '2026-12-31' }).then(setDeptData);
  }, []);

  const tooltipStyle = { background: '#161b22', border: '1px solid #30363d', color: '#e6edf3' };

  return (
    <div className="space-y-5">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-white">Company AI Usage</h1>
        <p className="text-sm mt-0.5" style={{ color: '#8b949e' }}>Token usage and cost analytics across all teams</p>
      </div>

      {/* Stat Cards */}
      <div className="grid grid-cols-4 gap-4">
        <StatCard label="Total Companies" value={summary.companies} />
        <StatCard label="Total Tokens" value={summary.total_tokens?.toLocaleString()} sub="across all prompts" />
        <StatCard label="Active Vendors" value={summary.vendors} />
        <StatCard label="Active Employees" value={summary.employees} sub="92% license utilization" />
      </div>

      {/* Middle row: Dept bar + Vendor donut */}
      <div className="grid grid-cols-5 gap-4">
        <div className="col-span-3 p-5" style={CARD_STYLE}>
          <p className="text-sm font-semibold text-white mb-1">Usage by Department</p>
          <p className="text-xs mb-4" style={{ color: '#8b949e' }}>Token distribution across departments (Apple, Japan)</p>
          <ResponsiveContainer width="100%" height={220}>
            <BarChart data={deptData} margin={{ top: 0, right: 0, left: -20, bottom: 0 }}>
              <XAxis dataKey="department_name" tick={{ fill: '#8b949e', fontSize: 12 }} axisLine={false} tickLine={false} />
              <YAxis tick={{ fill: '#8b949e', fontSize: 12 }} axisLine={false} tickLine={false} />
              <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'rgba(255,255,255,0.04)' }} />
              <Bar dataKey="total_tokens" fill="#3b82f6" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="col-span-2 p-5" style={CARD_STYLE}>
          <p className="text-sm font-semibold text-white mb-1">Vendor Distribution</p>
          <p className="text-xs mb-2" style={{ color: '#8b949e' }}>Token share by AI vendor</p>
          <ResponsiveContainer width="100%" height={220}>
            <PieChart>
              <Pie data={vendorData} dataKey="total_tokens" nameKey="vendor_name"
                cx="50%" cy="50%" innerRadius={55} outerRadius={85} paddingAngle={3}>
                {vendorData.map((_, i) => (
                  <Cell key={i} fill={VENDOR_COLORS[i % VENDOR_COLORS.length]} />
                ))}
              </Pie>
              <Tooltip contentStyle={tooltipStyle}
                formatter={(v, n) => [v?.toLocaleString() + ' tokens', n]} />
              <Legend iconType="circle" iconSize={8}
                formatter={(v) => <span style={{ color: '#8b949e', fontSize: 12 }}>{v}</span>} />
            </PieChart>
          </ResponsiveContainer>
          <div className="mt-2 space-y-1">
            {vendorData.map((v, i) => (
              <div key={i} className="flex justify-between text-xs" style={{ color: '#8b949e' }}>
                <span className="flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full inline-block" style={{ background: VENDOR_COLORS[i % VENDOR_COLORS.length] }} />
                  {v.vendor_name}
                </span>
                <span className="text-white">{v.percentage}%</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Model leaderboard */}
      <div className="p-5" style={CARD_STYLE}>
        <div className="flex justify-between items-center mb-4">
          <p className="text-sm font-semibold text-white">Model Performance Leaderboard</p>
          <span className="text-xs text-blue-400">Top 5 by token usage</span>
        </div>
        <div className="space-y-3">
          {leaderboard.map((m) => (
            <div key={m.rank} className="flex items-center gap-4">
              <span className="w-7 h-7 rounded-md flex items-center justify-center text-xs font-bold text-white flex-shrink-0"
                style={{ background: m.rank === 1 ? '#3b82f6' : '#21262d' }}>
                {String(m.rank).padStart(2, '0')}
              </span>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-white truncate">{m.model_name}</p>
                <p className="text-xs" style={{ color: '#8b949e' }}>via {m.vendor_name}</p>
              </div>
              <span className="text-sm font-semibold text-white">{m.total_tokens?.toLocaleString()} tokens</span>
            </div>
          ))}
        </div>
      </div>

      {/* 4 Query Cards */}
      <div>
        <p className="text-sm font-semibold text-white mb-3">Analytical Reports</p>
        <div className="grid grid-cols-2 gap-4">

          <QueryCard title="Token Spend Per Employee">
            <div className="grid grid-cols-3 gap-2">
              {['name','department','company'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={spendP[k]} onChange={e => setSpendP(p => ({...p,[k]:e.target.value}))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getEmployeeSpend(spendP).then(setSpendR)}>Run Query</Button>
            {spendR !== null && (
              <p className="text-sm">Total tokens: <span className="text-blue-400 font-semibold">{spendR?.total_tokens ?? 0}</span></p>
            )}
          </QueryCard>

          <QueryCard title="Top Token User by Employee">
            <div className="grid grid-cols-3 gap-2">
              {['company','start','end'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={topEmpP[k]} onChange={e => setTopEmpP(p => ({...p,[k]:e.target.value}))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getTopEmployee(topEmpP).then(setTopEmpR)}>Run Query</Button>
            {topEmpR && (
              <p className="text-sm"><span className="text-white font-medium">{topEmpR.name}</span>
                <span style={{ color: '#8b949e' }}> — </span>
                <span className="text-blue-400 font-semibold">{topEmpR.total_tokens?.toLocaleString()} tokens</span>
              </p>
            )}
          </QueryCard>

          <QueryCard title="Tokens by Department + Region">
            <div className="grid grid-cols-4 gap-2">
              {['company','region','start','end'].map(k => (
                <div key={k}>
                  <p className="text-xs mb-1 capitalize" style={{ color: '#8b949e' }}>{k}</p>
                  <DarkInput value={deptP[k]} onChange={e => setDeptP(p => ({...p,[k]:e.target.value}))} />
                </div>
              ))}
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getDepartmentTokens(deptP).then(r => { setDeptR(r); setDeptData(r); })}>Run Query</Button>
            {deptR.length > 0 && (
              <div className="space-y-1">
                {deptR.map(d => (
                  <div key={d.department_name} className="flex justify-between text-xs">
                    <span style={{ color: '#8b949e' }}>{d.department_name}</span>
                    <span className="text-blue-400 font-medium">{d.total_tokens?.toLocaleString()}</span>
                  </div>
                ))}
              </div>
            )}
          </QueryCard>

          <QueryCard title="Most-Used Model per Company">
            <div>
              <p className="text-xs mb-1" style={{ color: '#8b949e' }}>company</p>
              <DarkInput value={modelP.company} onChange={e => setModelP({ company: e.target.value })} />
            </div>
            <Button size="sm" className="bg-blue-600 hover:bg-blue-700 text-white"
              onClick={() => getTopModel(modelP).then(setModelR)}>Run Query</Button>
            {modelR && (
              <div className="space-y-1 text-sm">
                <p className="text-white font-medium">{modelR.model_name}</p>
                <div className="flex gap-4">
                  <span style={{ color: '#8b949e' }}>{modelR.prompt_count} prompts</span>
                  <span className="text-blue-400">{modelR.total_tokens?.toLocaleString()} tokens</span>
                  <span className="text-green-400">${Number(modelR.total_spend).toFixed(4)}</span>
                </div>
              </div>
            )}
          </QueryCard>

        </div>
      </div>
    </div>
  );
}
```

- [ ] **Step 2: Verify dashboard matches reference screenshots**

Open `http://localhost:5173/dashboard`. Check:
- Dark background `#0d1117` throughout
- 4 stat cards across top with white numbers
- Department bar chart loads with Apple/Japan data on mount
- Vendor donut chart shows 3 vendors with percentages
- Model leaderboard shows ranked list with blue badge on rank 1
- All 4 query cards functional — run each and verify expected results

Expected query results from seed:
- Employee spend → `425` (Alex Moore, Sales, Lighthouse Media)
- Top employee → `Logan Patel` (Northwind Analytics)
- Dept tokens → Sales + Operations rows (Apple, Japan)
- Top model → one model with spend figure (Meta)

- [ ] **Step 3: Commit**

```bash
git add client/src/pages/Dashboard.jsx
git commit -m "feat: dark theme dashboard — stat cards, dept bar, vendor donut, model leaderboard, 4 query panels"
```

---

## Task 12A: SQL Console Page

**Files:**
- Create: `client/src/pages/SqlConsole.jsx`

- [ ] **Step 1: Write `client/src/pages/SqlConsole.jsx`**

```jsx
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { runSqlQuery } from '../api/sql';

const starterSql = `SELECT vendor_id, vendor_name, vendor_address
FROM Vendors
ORDER BY vendor_id;`;

export default function SqlConsole() {
  const [sql, setSql] = useState(starterSql);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const run = async () => {
    setLoading(true);
    setError('');
    try {
      setResult(await runSqlQuery(sql));
    } catch (err) {
      setResult(null);
      setError(err.response?.data?.error || 'SQL query failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">SQL Console</h1>
        <Button onClick={run} disabled={loading}>{loading ? 'Running...' : 'Run Query'}</Button>
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">Query</CardTitle></CardHeader>
        <CardContent>
          <textarea
            value={sql}
            onChange={e => setSql(e.target.value)}
            className="h-56 w-full resize-y rounded border p-3 font-mono text-sm"
            spellCheck="false"
          />
          {error && <p className="mt-3 text-sm text-red-600">{error}</p>}
        </CardContent>
      </Card>

      {result && (
        <Card>
          <CardHeader><CardTitle className="text-base">Results ({result.rowCount} rows)</CardTitle></CardHeader>
          <CardContent>
            <div className="overflow-auto rounded border">
              <table className="w-full text-sm">
                <thead className="bg-gray-50">
                  <tr>{result.columns.map(c => <th key={c} className="px-3 py-2 text-left font-medium">{c}</th>)}</tr>
                </thead>
                <tbody>
                  {result.rows.map((row, i) => (
                    <tr key={i} className="border-t">
                      {result.columns.map(c => <td key={c} className="px-3 py-2 font-mono">{String(row[c] ?? '')}</td>)}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
```

- [ ] **Step 2: Verify SQL console behavior**

Open `/sql`, run the default vendor query, and confirm the table renders rows. Then try `DELETE FROM Vendors` and confirm the backend rejects it with a visible error.

- [ ] **Step 3: Commit**

```bash
git add client/src/pages/SqlConsole.jsx client/src/App.jsx client/src/components/Layout.jsx client/src/api/sql.js
git commit -m "feat: SQL console page for read-only database queries"
```

---

## Task 13: CRUD Pages — Vendors, Models, Plans

**Files:** `client/src/pages/Vendors.jsx`, `Models.jsx`, `Plans.jsx`

- [ ] **Step 1: Write `client/src/pages/Vendors.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getVendors, createVendor, updateVendor, deleteVendor } from '../api/vendors';

function VendorForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ vendor_id: initialData?.vendor_id||'', vendor_name: initialData?.vendor_name||'', vendor_address: initialData?.vendor_address||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>Vendor ID</Label><Input value={form.vendor_id} onChange={set('vendor_id')} /></div>}
      <div><Label>Vendor Name</Label><Input value={form.vendor_name} onChange={set('vendor_name')} /></div>
      <div><Label>Address</Label><Input value={form.vendor_address} onChange={set('vendor_address')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Vendors() {
  const [data, setData] = useState([]);
  const load = () => getVendors().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Vendors"
      columns={[{key:'vendor_id',label:'ID'},{key:'vendor_name',label:'Name'},{key:'vendor_address',label:'Address'}]}
      data={data}
      onAdd={async d => { await createVendor(d); load(); }}
      onEdit={async (row,d) => { await updateVendor(row.vendor_id,d); load(); }}
      onDelete={async row => { await deleteVendor(row.vendor_id); load(); }}
      renderForm={props => <VendorForm {...props} />}
    />
  );
}
```

- [ ] **Step 2: Write `client/src/pages/Models.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getModels, createModel, updateModel, deleteModel } from '../api/models';

function ModelForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ model_id: initialData?.model_id||'', vendor_id: initialData?.vendor_id||'', model_name: initialData?.model_name||'', context_window: initialData?.context_window||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>Model ID</Label><Input value={form.model_id} onChange={set('model_id')} /></div>}
      <div><Label>Vendor ID</Label><Input value={form.vendor_id} onChange={set('vendor_id')} /></div>
      <div><Label>Model Name</Label><Input value={form.model_name} onChange={set('model_name')} /></div>
      <div><Label>Context Window</Label><Input type="number" value={form.context_window} onChange={set('context_window')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Models() {
  const [data, setData] = useState([]);
  const load = () => getModels().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Models"
      columns={[{key:'model_id',label:'ID'},{key:'vendor_name',label:'Vendor'},{key:'model_name',label:'Name'},{key:'context_window',label:'Context Window'}]}
      data={data}
      onAdd={async d => { await createModel(d); load(); }}
      onEdit={async (row,d) => { await updateModel(row.model_id,d); load(); }}
      onDelete={async row => { await deleteModel(row.model_id); load(); }}
      renderForm={props => <ModelForm {...props} />}
    />
  );
}
```

- [ ] **Step 3: Write `client/src/pages/Plans.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getPlans, createPlan, updatePlan, deletePlan } from '../api/plans';

function PlanForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ plan_id: initialData?.plan_id||'', vendor_id: initialData?.vendor_id||'', plan_name: initialData?.plan_name||'', max_prompts_per_week: initialData?.max_prompts_per_week||'', price_per_token: initialData?.price_per_token||'', discount_percentage: initialData?.discount_percentage||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>Plan ID</Label><Input value={form.plan_id} onChange={set('plan_id')} /></div>}
      <div><Label>Vendor ID</Label><Input value={form.vendor_id} onChange={set('vendor_id')} /></div>
      <div><Label>Plan Name</Label><Input value={form.plan_name} onChange={set('plan_name')} /></div>
      <div><Label>Max Prompts/Week</Label><Input type="number" value={form.max_prompts_per_week} onChange={set('max_prompts_per_week')} /></div>
      <div><Label>Price Per Token</Label><Input type="number" value={form.price_per_token} onChange={set('price_per_token')} /></div>
      <div><Label>Discount %</Label><Input type="number" value={form.discount_percentage} onChange={set('discount_percentage')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Plans() {
  const [data, setData] = useState([]);
  const load = () => getPlans().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Plans"
      columns={[{key:'plan_id',label:'ID'},{key:'vendor_name',label:'Vendor'},{key:'plan_name',label:'Name'},{key:'price_per_token',label:'Price/Token'},{key:'discount_percentage',label:'Discount %'}]}
      data={data}
      onAdd={async d => { await createPlan(d); load(); }}
      onEdit={async (row,d) => { await updatePlan(row.plan_id,d); load(); }}
      onDelete={async row => { await deletePlan(row.plan_id); load(); }}
      renderForm={props => <PlanForm {...props} />}
    />
  );
}
```

- [ ] **Step 4: Commit**

```bash
git add client/src/pages/Vendors.jsx client/src/pages/Models.jsx client/src/pages/Plans.jsx
git commit -m "feat: CRUD pages for Vendors, Models, Plans"
```

---

## Task 14: CRUD Pages — Companies, Departments, Employees, PersonalUsers

**Files:** `Companies.jsx`, `Departments.jsx`, `Employees.jsx`, `PersonalUsers.jsx`

- [ ] **Step 1: Write `client/src/pages/Companies.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getCompanies, createCompany, updateCompany, deleteCompany } from '../api/companies';

function CompanyForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ company_id: initialData?.company_id||'', plan_id: initialData?.plan_id||'', company_name: initialData?.company_name||'', company_address: initialData?.company_address||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>Company ID</Label><Input value={form.company_id} onChange={set('company_id')} /></div>}
      <div><Label>Plan ID</Label><Input value={form.plan_id} onChange={set('plan_id')} /></div>
      <div><Label>Company Name</Label><Input value={form.company_name} onChange={set('company_name')} /></div>
      <div><Label>Address</Label><Input value={form.company_address} onChange={set('company_address')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Companies() {
  const [data, setData] = useState([]);
  const load = () => getCompanies().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Companies"
      columns={[{key:'company_id',label:'ID'},{key:'company_name',label:'Name'},{key:'plan_name',label:'Plan'},{key:'company_address',label:'Address'}]}
      data={data}
      onAdd={async d => { await createCompany(d); load(); }}
      onEdit={async (row,d) => { await updateCompany(row.company_id,d); load(); }}
      onDelete={async row => { await deleteCompany(row.company_id); load(); }}
      renderForm={props => <CompanyForm {...props} />}
    />
  );
}
```

- [ ] **Step 2: Write `client/src/pages/Departments.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getDepartments, createDepartment, updateDepartment, deleteDepartment } from '../api/departments';

function DeptForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ department_id: initialData?.department_id||'', company_id: initialData?.company_id||'', department_name: initialData?.department_name||'', region: initialData?.region||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>Dept ID</Label><Input value={form.department_id} onChange={set('department_id')} /></div>}
      <div><Label>Company ID</Label><Input value={form.company_id} onChange={set('company_id')} /></div>
      <div><Label>Dept Name</Label><Input value={form.department_name} onChange={set('department_name')} /></div>
      <div><Label>Region</Label><Input value={form.region} onChange={set('region')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Departments() {
  const [data, setData] = useState([]);
  const load = () => getDepartments().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Departments"
      columns={[{key:'department_id',label:'ID'},{key:'company_name',label:'Company'},{key:'department_name',label:'Name'},{key:'region',label:'Region'}]}
      data={data}
      onAdd={async d => { await createDepartment(d); load(); }}
      onEdit={async (row,d) => { await updateDepartment(row.department_id,d); load(); }}
      onDelete={async row => { await deleteDepartment(row.department_id); load(); }}
      renderForm={props => <DeptForm {...props} />}
    />
  );
}
```

- [ ] **Step 3: Write `client/src/pages/Employees.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getEmployees, createEmployee, updateEmployee, deleteEmployee } from '../api/employees';

function EmployeeForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ ssn: initialData?.ssn||'', department_id: initialData?.department_id||'', chat_history_id: initialData?.chat_history_id||'', name: initialData?.name||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>SSN</Label><Input value={form.ssn} onChange={set('ssn')} placeholder="XXX-XX-XXXX" /></div>}
      <div><Label>Department ID</Label><Input value={form.department_id} onChange={set('department_id')} /></div>
      <div><Label>Chat History ID</Label><Input value={form.chat_history_id} onChange={set('chat_history_id')} /></div>
      <div><Label>Name</Label><Input value={form.name} onChange={set('name')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function Employees() {
  const [data, setData] = useState([]);
  const load = () => getEmployees().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Employees"
      columns={[{key:'ssn',label:'SSN'},{key:'name',label:'Name'},{key:'company_name',label:'Company'},{key:'department_name',label:'Department'}]}
      data={data}
      onAdd={async d => { await createEmployee(d); load(); }}
      onEdit={async (row,d) => { await updateEmployee(row.ssn,d); load(); }}
      onDelete={async row => { await deleteEmployee(row.ssn); load(); }}
      renderForm={props => <EmployeeForm {...props} />}
    />
  );
}
```

- [ ] **Step 4: Write `client/src/pages/PersonalUsers.jsx`**

```jsx
import { useEffect, useState } from 'react';
import DataTable from '../components/DataTable';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { getPersonalUsers, createPersonalUser, updatePersonalUser, deletePersonalUser } from '../api/personalUsers';

function PersonalUserForm({ initialData, onSubmit, onCancel }) {
  const [form, setForm] = useState({ ssn: initialData?.ssn||'', chat_history_id: initialData?.chat_history_id||'', plan_id: initialData?.plan_id||'', region: initialData?.region||'' });
  const set = k => e => setForm(f => ({...f,[k]:e.target.value}));
  return (
    <div className="space-y-3">
      {!initialData && <div><Label>SSN</Label><Input value={form.ssn} onChange={set('ssn')} /></div>}
      <div><Label>Chat History ID</Label><Input value={form.chat_history_id} onChange={set('chat_history_id')} /></div>
      <div><Label>Plan ID</Label><Input value={form.plan_id} onChange={set('plan_id')} /></div>
      <div><Label>Region</Label><Input value={form.region} onChange={set('region')} /></div>
      <div className="flex gap-2"><Button onClick={() => onSubmit(form)}>Save</Button><Button variant="outline" onClick={onCancel}>Cancel</Button></div>
    </div>
  );
}

export default function PersonalUsers() {
  const [data, setData] = useState([]);
  const load = () => getPersonalUsers().then(setData);
  useEffect(() => { load(); }, []);
  return (
    <DataTable title="Personal Users"
      columns={[{key:'ssn',label:'SSN'},{key:'plan_name',label:'Plan'},{key:'region',label:'Region'}]}
      data={data}
      onAdd={async d => { await createPersonalUser(d); load(); }}
      onEdit={async (row,d) => { await updatePersonalUser(row.ssn,d); load(); }}
      onDelete={async row => { await deletePersonalUser(row.ssn); load(); }}
      renderForm={props => <PersonalUserForm {...props} />}
    />
  );
}
```

- [ ] **Step 5: Commit**

```bash
git add client/src/pages/
git commit -m "feat: CRUD pages for Companies, Departments, Employees, PersonalUsers"
```

---

## Task 15: Deployment — Render (Backend) + Vercel (Frontend)

**Files:**
- Create: `server/render.yaml`
- Create: `client/vercel.json`

- [ ] **Step 1: Write `server/render.yaml`**

```yaml
services:
  - type: web
    name: token-tracker-api
    env: docker
    rootDir: server
    dockerfilePath: ./Dockerfile
    envVars:
      - key: JWT_SECRET
        generateValue: true
      - key: PORT
        value: 3001
      - key: SQLITE_DB_PATH
        value: /var/data/database.db
    disk:
      name: sqlite-data
      mountPath: /var/data
      sizeGB: 1
```

Note: The `disk` section mounts a **persistent disk** so `database.db` survives redeploys. `application.properties` already reads `SQLITE_DB_PATH`, so Render must set it to `/var/data/database.db`.

- [ ] **Step 2: Add `server/Dockerfile` for the Java backend**

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 3001
CMD ["java", "-jar", "app.jar"]
```

- [ ] **Step 3: Confirm production CORS config**

`SecurityConfig` must read `${app.client-origin}` from `CLIENT_ORIGIN`, defaulting to `http://localhost:5173`. Add `CLIENT_ORIGIN` to Render env vars after deploying the frontend.

- [ ] **Step 4: Write `client/vercel.json`**

```json
{
  "rewrites": [{ "source": "/(.*)", "destination": "/index.html" }]
}
```

- [ ] **Step 5: Set Vercel environment variable**

In `client/.env.production` (Vercel reads this on build):
```
VITE_API_URL=https://your-render-service.onrender.com/api
```

Replace with your actual Render service URL after deploying the backend.

- [ ] **Step 6: Deploy backend to Render**

1. Push repo to GitHub
2. Go to render.com → New → Web Service → connect repo
3. Use the `server/render.yaml` blueprint or set root directory to `server/`
4. Runtime: Docker
5. Dockerfile path: `server/Dockerfile`
6. Add env var: `JWT_SECRET=<any long random string>`
7. Add env var: `SQLITE_DB_PATH=/var/data/database.db`
8. Add a Disk: mount path `/var/data`, size 1 GB
9. Deploy → copy the service URL (e.g. `https://token-tracker-api.onrender.com`)

- [ ] **Step 7: Deploy frontend to Vercel**

1. Go to vercel.com → New Project → connect same repo
2. Set root directory to `client/`
3. Framework: Vite
4. Add env var: `VITE_API_URL=https://token-tracker-api.onrender.com/api`
5. Deploy → copy the Vercel URL

- [ ] **Step 8: Update CORS on Render**

In Render dashboard → Environment → add:
```
CLIENT_ORIGIN=https://your-project.vercel.app
```

Redeploy.

- [ ] **Step 9: Commit**

```bash
git add server/render.yaml server/Dockerfile client/vercel.json
git commit -m "feat: Render + Vercel deployment config with persistent SQLite disk"
```

---

## Task 16: End-to-End Verification

- [ ] **Step 1: Local verification — start both servers**

```bash
# Terminal 1
cd server && mvn spring-boot:run
# Terminal 2
cd client && npm run dev
```

- [ ] **Step 2: Test auth flow**

Open `http://localhost:5173`. Should redirect to `/login`. Login `admin@gmail.com`/`admin123` → lands on Dashboard.

- [ ] **Step 3: Test all 4 dashboard queries (expected results)**

| Query | Inputs | Expected |
|-------|--------|----------|
| A - Employee Spend | Alex Moore, Sales, Lighthouse Media | 425 tokens |
| B - Top Employee | Northwind Analytics, 2026-01-01 to 2026-12-31 | Logan Patel |
| C - Dept Tokens | Apple, Japan, 2026-01-01 to 2026-03-31 | Bar chart with Sales + Operations |
| D - Top Model | Meta | One model with spend estimate |

- [ ] **Step 4: Test CRUD on each page**

For each of the 8 CRUD pages: add a record, verify it appears, edit it, verify change, delete it, verify removal.

- [ ] **Step 5: Test SQL console**

Open `/sql`, run:
```sql
SELECT company_name, company_address
FROM Company
ORDER BY company_name;
```

Expected: a result table with seeded companies. Then run `DROP TABLE Vendors;` and confirm the UI shows the backend validation error and the table still exists.

- [ ] **Step 6: Test both transactions via curl**

```bash
TOKEN=$(curl -s -X POST http://localhost:3001/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin@gmail.com","password":"admin123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# Onboard transaction
curl -X POST http://localhost:3001/api/companies/onboard \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"plan_id":99,"vendor_id":1,"max_prompts_per_week":500,"price_per_token":0.002,"plan_name":"Test Plan","discount_percentage":5,"company_id":99,"company_address":"123 Test St","company_name":"Test Co","department_id":99,"department_name":"R&D","region":"East"}'
# Expected: {"company_id":99}

# Log prompt transaction
curl -X POST http://localhost:3001/api/employees/log-prompt \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"prompt_id":99,"model_id":1,"prompt_date":"2026-04-27","token_usage":300,"prompt_time":"10:00:00","chat_history_id":99,"usage_type":"work"}'
# Expected: {"prompt_id":99}
```

- [ ] **Step 7: Final commit**

```bash
git add .
git commit -m "chore: verified CRUD, dashboard, SQL console, and transactions end-to-end"
```

---

## Summary

| Layer | Technology | Key Files |
|-------|-----------|-----------|
| DB | SQLite via JDBC (`org.xerial:sqlite-jdbc`) | `server/src/main/resources/schema.sql`, `server/src/main/resources/seed.sql`, `DatabaseInitializer.java` |
| API | Java + Spring Boot + JDBC | `server/src/main/java/com/tokentracker/controller/*.java`, `server/src/main/java/com/tokentracker/dao/*.java` |
| Auth | JWT (hardcoded admin) | `AuthController.java`, `SecurityConfig.java`, `JwtAuthFilter.java` |
| Transactions | JDBC `Connection` commit/rollback | `POST /companies/onboard`, `POST /employees/log-prompt` |
| UI shell | React + Vite + React Router | `client/src/App.jsx`, `client/src/components/Layout.jsx` |
| CRUD UI | shadcn/ui + DataTable | `client/src/pages/*.jsx` |
| Dashboard | recharts BarChart | `client/src/pages/Dashboard.jsx` |
| SQL console | Read-only SQL query UI | `SqlController.java`, `client/src/pages/SqlConsole.jsx`, `client/src/api/sql.js` |
| Backend deploy | Render Docker service (persistent disk) | `server/render.yaml`, `server/Dockerfile` |
| Frontend deploy | Vercel | `client/vercel.json` |
