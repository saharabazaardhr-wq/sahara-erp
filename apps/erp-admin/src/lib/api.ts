// Typed client for the Sahara Bazaar ERP API (/api/v1).
// Attaches the OAuth2 bearer token and an idempotency key for writes (Blueprint §9).
import { getToken } from './token';

const BASE = process.env.NEXT_PUBLIC_ERP_API_URL ?? '/api/v1';

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Product { id: string; sku: string; name: string; sellingPrice: number | null; mrp: number | null; status: string; version: number; }
export interface Supplier { id: string; code: string; legalName: string; gstin: string | null; creditDays: number; onboardingStatus: string; status: string; version: number; }
export interface Availability { productId: string; storeId: string | null; onHand: number; reserved: number; availableToSell: number; }
export interface PurchaseOrder { id: string; documentNo: string; supplierId: string; status: string; version: number; }
export interface GoodsReceipt { id: string; documentNo: string; supplierId: string; status: string; version: number; }
export interface Promotion { id: string; code: string; name: string; promoType: string; status: string; version: number; }
export interface Account { id: string; code: string; name: string; accountType: string; version: number; }
export interface Journal { id: string; documentNo: string; voucherType: string; status: string; totalDebit: number; totalCredit: number; version: number; }

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json', ...(init.headers as Record<string, string>) };
  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  if (init.method && init.method !== 'GET') headers['Idempotency-Key'] = crypto.randomUUID();
  const res = await fetch(`${BASE}${path}`, { ...init, headers, cache: 'no-store' });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message ?? `API error ${res.status}`);
  }
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

const post = (p: string, body: unknown) => request(p, { method: 'POST', body: JSON.stringify(body) });

export const productsApi = {
  list: (q = '', page = 0, size = 20) => request<PageResponse<Product>>(`/products?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/products', b) as Promise<Product>,
};
export const suppliersApi = {
  list: (q = '', page = 0, size = 20) => request<PageResponse<Supplier>>(`/suppliers?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/suppliers', b) as Promise<Supplier>,
  setOnboarding: (id: string, onboardingStatus: string) => post(`/suppliers/${id}/onboarding-status`, { onboardingStatus }) as Promise<Supplier>,
};
export const inventoryApi = {
  availability: (productId: string, storeId?: string) =>
    request<Availability>(`/inventory/availability?productId=${productId}${storeId ? `&storeId=${storeId}` : ''}`),
};
export const purchaseOrdersApi = {
  list: (page = 0, size = 20) => request<PageResponse<PurchaseOrder>>(`/purchase-orders?page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/purchase-orders', b) as Promise<PurchaseOrder>,
  approve: (id: string) => post(`/purchase-orders/${id}/approve`, {}) as Promise<PurchaseOrder>,
};
export const goodsReceiptsApi = {
  list: (page = 0, size = 20) => request<PageResponse<GoodsReceipt>>(`/goods-receipts?page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/goods-receipts', b) as Promise<GoodsReceipt>,
  post: (id: string) => post(`/goods-receipts/${id}/post`, {}) as Promise<GoodsReceipt>,
};
export const promotionsApi = {
  list: (page = 0, size = 20) => request<PageResponse<Promotion>>(`/promotions?page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/promotions', b) as Promise<Promotion>,
  activate: (id: string) => post(`/promotions/${id}/activate`, {}) as Promise<Promotion>,
};
export const accountsApi = {
  list: (page = 0, size = 50) => request<PageResponse<Account>>(`/accounts?page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/accounts', b) as Promise<Account>,
};
export const journalsApi = {
  list: (page = 0, size = 50) => request<PageResponse<Journal>>(`/journals?page=${page}&size=${size}`),
  get: (id: string) => request<Row>(`/journals/${id}`),
  create: (b: Record<string, unknown>) => post('/journals', b) as Promise<Journal>,
  post: (id: string) => post(`/journals/${id}/post`, {}) as Promise<Journal>,
  reverse: (id: string) => post(`/journals/${id}/reverse`, {}) as Promise<Journal>,
};
export const periodsApi = {
  list: () => request<Row[]>(`/periods`),
  create: (b: Record<string, unknown>) => post('/periods', b) as Promise<Row>,
  close: (id: string) => post(`/periods/${id}/close`, {}) as Promise<Row>,
  reopen: (id: string, reason: string) => post(`/periods/${id}/reopen`, { reason }) as Promise<Row>,
};
export const storesApi = {
  list: () => request<Row[]>(`/stores`),
  create: (b: Record<string, unknown>) => post('/stores', b) as Promise<Row>,
};
export const financeApi = {
  dashboard: () => request<Row>(`/finance/dashboard`),
  trialBalance: (asOf = '') => request<Row>(`/finance/trial-balance${asOf ? `?asOf=${asOf}` : ''}`),
  generalLedger: (accountId: string, from = '', to = '') =>
    request<Row>(`/finance/general-ledger?accountId=${accountId}${from ? `&from=${from}` : ''}${to ? `&to=${to}` : ''}`),
  pnl: (from = '', to = '') => request<Row>(`/finance/pnl?${from ? `from=${from}&` : ''}${to ? `to=${to}` : ''}`),
  balanceSheet: (asOf = '') => request<Row>(`/finance/balance-sheet${asOf ? `?asOf=${asOf}` : ''}`),
  receivables: (asOf = '') => request<Row[]>(`/finance/receivables${asOf ? `?asOf=${asOf}` : ''}`),
  payables: (asOf = '') => request<Row[]>(`/finance/payables${asOf ? `?asOf=${asOf}` : ''}`),
  dayBook: (from = '', to = '') => request<Row[]>(`/finance/day-book?${from ? `from=${from}&` : ''}${to ? `to=${to}` : ''}`),
  gstSummary: (from = '', to = '') => request<Row>(`/finance/gst-summary?${from ? `from=${from}&` : ''}${to ? `to=${to}` : ''}`),
  branchPnl: (from = '', to = '') => request<Row[]>(`/finance/branch-pnl?${from ? `from=${from}&` : ''}${to ? `to=${to}` : ''}`),
  // registers (F4-F7)
  budgets: () => request<Row[]>(`/finance/budgets`),
  createBudget: (b: Record<string, unknown>) => post('/finance/budgets', b) as Promise<Row>,
  budgetVsActual: (period: string) => request<Row[]>(`/finance/budget-vs-actual?period=${period}`),
  loans: () => request<Row[]>(`/finance/loans`),
  createLoan: (b: Record<string, unknown>) => post('/finance/loans', b) as Promise<Row>,
  tds: () => request<Row[]>(`/finance/tds`),
  createTds: (b: Record<string, unknown>) => post('/finance/tds', b) as Promise<Row>,
  fixedAssets: () => request<Row[]>(`/finance/fixed-assets`),
  createAsset: (b: Record<string, unknown>) => post('/finance/fixed-assets', b) as Promise<Row>,
  costCenters: () => request<Row[]>(`/finance/cost-centers`),
  createCostCenter: (b: Record<string, unknown>) => post('/finance/cost-centers', b) as Promise<Row>,
};
// Finance F2 · Module 8 — Cash Management
export const cashApi = {
  books: () => request<Row[]>(`/finance/cash/books`),
  createBook: (b: Record<string, unknown>) => post('/finance/cash/books', b) as Promise<Row>,
  move: (b: Record<string, unknown>) => post('/finance/cash/movements', b) as Promise<Row>,
  day: (cashBookId: string, date = '') =>
    request<Row>(`/finance/cash/day?cashBookId=${cashBookId}${date ? `&date=${date}` : ''}`),
  lockDay: (b: Record<string, unknown>) => post('/finance/cash/day/lock', b) as Promise<Row>,
  reopenDay: (b: Record<string, unknown>) => post('/finance/cash/day/reopen', b) as Promise<Row>,
  openTill: (b: Record<string, unknown>) => post('/finance/cash/till/open', b) as Promise<Row>,
  closeTill: (id: string, b: Record<string, unknown>) => post(`/finance/cash/till/${id}/close`, b) as Promise<Row>,
  approveTill: (id: string, b: Record<string, unknown>) => post(`/finance/cash/till/${id}/approve`, b) as Promise<Row>,
  tills: (branchId = '') => request<Row[]>(`/finance/cash/tills${branchId ? `?branchId=${branchId}` : ''}`),
  till: (id: string) => request<Row>(`/finance/cash/till/${id}`),
};
export const reportsApi = {
  dailySales: () => request<Record<string, unknown>[]>(`/reports/daily-sales`),
  supplierAgeing: () => request<Record<string, unknown>[]>(`/reports/supplier-ageing`),
  nearExpiry: () => request<Record<string, unknown>[]>(`/reports/near-expiry`),
};

// ---------------------------------------------------------------------------
// Additional modules (go-live): POS, CRM, HR, Orders, Returns, Maintenance, Ops
// Rows are typed loosely as Row so tables render whatever the API returns.
// ---------------------------------------------------------------------------
export type Row = Record<string, unknown>;

// Auth — username/password → bearer token
export interface LoginResponse { token: string; tokenType: string; expiresInSeconds: number; fullName: string; username: string; }
export const authApi = {
  login: (username: string, password: string) =>
    post('/auth/login', { username, password }) as Promise<LoginResponse>,
};

// POS / Sales (sales are created at the till / customer app; admin looks them up)
export const salesApi = {
  get: (id: string) => request<Row>(`/sales/${id}`),
};

// CRM — customers + loyalty
export const customersApi = {
  list: (q = '', page = 0, size = 20) =>
    request<PageResponse<Row>>(`/customers?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/customers', b) as Promise<Row>,
  loyalty: (id: string) => request<Row>(`/customers/${id}/loyalty`),
};

// HR — employees (full digital file), documents + attendance
export const hrApi = {
  employees: (q = '', page = 0, size = 20) =>
    request<PageResponse<Row>>(`/employees?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  getEmployee: (id: string) => request<Row>(`/employees/${id}`),
  createEmployee: (b: Record<string, unknown>) => post('/employees', b) as Promise<Row>,
  documents: (id: string) => request<Row[]>(`/employees/${id}/documents`),
  addDocument: (id: string, b: Record<string, unknown>) => post(`/employees/${id}/documents`, b) as Promise<Row>,
  verifyDocument: (docId: string) => post(`/documents/${docId}/verify`, {}) as Promise<Row>,
  verifyKyc: (id: string, status: string) => post(`/employees/${id}/verify-kyc`, { status }) as Promise<Row>,
  checkIn: (b: Record<string, unknown>) => post('/attendance/check-in', b) as Promise<Row>,
  checkOut: (b: Record<string, unknown>) => post('/attendance/check-out', b) as Promise<Row>,
};

// Orders + deliveries
export const ordersApi = {
  list: (page = 0, size = 20) => request<PageResponse<Row>>(`/orders?page=${page}&size=${size}`),
  pick: (id: string) => post(`/orders/${id}/pick`, {}) as Promise<Row>,
  pack: (id: string) => post(`/orders/${id}/pack`, {}) as Promise<Row>,
  dispatch: (id: string) => post(`/orders/${id}/dispatch`, {}) as Promise<Row>,
  cancel: (id: string) => post(`/orders/${id}/cancel`, {}) as Promise<Row>,
};
export const deliveriesApi = {
  list: (page = 0, size = 20) => request<PageResponse<Row>>(`/deliveries?page=${page}&size=${size}`),
  updateStatus: (id: string, b: Record<string, unknown>) => post(`/deliveries/${id}/status`, b) as Promise<Row>,
};

// Returns
export const returnsApi = {
  list: (page = 0, size = 20) => request<PageResponse<Row>>(`/sale-returns?page=${page}&size=${size}`),
  process: (id: string) => post(`/sale-returns/${id}/process`, {}) as Promise<Row>,
};

// Maintenance — equipment, breakdown tickets, incidents
export const maintenanceApi = {
  equipment: (page = 0, size = 20) => request<PageResponse<Row>>(`/equipment?page=${page}&size=${size}`),
  createEquipment: (b: Record<string, unknown>) => post('/equipment', b) as Promise<Row>,
  tickets: (page = 0, size = 20) => request<PageResponse<Row>>(`/breakdown-tickets?page=${page}&size=${size}`),
  raiseTicket: (b: Record<string, unknown>) => post('/breakdown-tickets', b) as Promise<Row>,
  resolveTicket: (id: string) => post(`/breakdown-tickets/${id}/resolve`, {}) as Promise<Row>,
  incidents: (page = 0, size = 20) => request<PageResponse<Row>>(`/incidents?page=${page}&size=${size}`),
  logIncident: (b: Record<string, unknown>) => post('/incidents', b) as Promise<Row>,
};

// Ops — floor tasks + wastage
export const opsApi = {
  tasks: (page = 0, size = 20) => request<PageResponse<Row>>(`/tasks?page=${page}&size=${size}`),
  createTask: (b: Record<string, unknown>) => post('/tasks', b) as Promise<Row>,
  taskAction: (id: string, b: Record<string, unknown>) => post(`/tasks/${id}/action`, b) as Promise<Row>,
  wastage: (page = 0, size = 20) => request<PageResponse<Row>>(`/wastage?page=${page}&size=${size}`),
  postWastage: (id: string) => post(`/wastage/${id}/post`, {}) as Promise<Row>,
};

// HRMS — Recruitment (#03) + Joining (#04)
export const recruitmentApi = {
  requisitions: (page = 0, size = 20) => request<PageResponse<Row>>(`/requisitions?page=${page}&size=${size}`),
  createRequisition: (b: Record<string, unknown>) => post('/requisitions', b) as Promise<Row>,
  approveRequisition: (id: string) => post(`/requisitions/${id}/approve`, {}) as Promise<Row>,
  candidates: (page = 0, size = 20) => request<PageResponse<Row>>(`/candidates?page=${page}&size=${size}`),
  createCandidate: (b: Record<string, unknown>) => post('/candidates', b) as Promise<Row>,
  candidateStatus: (id: string, b: Record<string, unknown>) => post(`/candidates/${id}/status`, b) as Promise<Row>,
  offers: (page = 0, size = 20) => request<PageResponse<Row>>(`/offers?page=${page}&size=${size}`),
  createOffer: (b: Record<string, unknown>) => post('/offers', b) as Promise<Row>,
  offerStatus: (id: string, status: string) => post(`/offers/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
};

export const joiningApi = {
  list: (page = 0, size = 20) => request<PageResponse<Row>>(`/joinings?page=${page}&size=${size}`),
  create: (b: Record<string, unknown>) => post('/joinings', b) as Promise<Row>,
  checklist: (id: string, b: Record<string, unknown>) => post(`/joinings/${id}/checklist`, b) as Promise<Row>,
};

// HRMS Phase 2 — Attendance, Roster, Leave, Overtime
export const timeApi = {
  attendance: (date = '', page = 0, size = 50) =>
    request<PageResponse<Row>>(`/attendance?${date ? `date=${date}&` : ''}page=${page}&size=${size}`),
  mark: (b: Record<string, unknown>) => post('/attendance/mark', b) as Promise<Row>,
  range: (from: string, to: string) => request<Row[]>(`/attendance/range?from=${from}&to=${to}`),
  roster: (page = 0, size = 50) => request<PageResponse<Row>>(`/roster?page=${page}&size=${size}`),
  createRoster: (b: Record<string, unknown>) => post('/roster', b) as Promise<Row>,
  leaves: (page = 0, size = 20) => request<PageResponse<Row>>(`/leaves?page=${page}&size=${size}`),
  applyLeave: (b: Record<string, unknown>) => post('/leaves', b) as Promise<Row>,
  decideLeave: (id: string, status: string) => post(`/leaves/${id}/decide?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  leaveBalance: (empId: string) => request<Row[]>(`/employees/${empId}/leave-balance`),
  overtime: (page = 0, size = 20) => request<PageResponse<Row>>(`/overtime?page=${page}&size=${size}`),
  requestOvertime: (b: Record<string, unknown>) => post('/overtime', b) as Promise<Row>,
  decideOvertime: (id: string, status: string) => post(`/overtime/${id}/decide?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
};

// HRMS Phase 3 — Payroll, PF/ESI, Advances, Reimbursement
export const payrollApi = {
  structures: () => request<Row[]>(`/salary-structures`),
  upsertStructure: (b: Record<string, unknown>) => request<Row>('/salary-structures', { method: 'PUT', body: JSON.stringify(b) }),
  statutory: () => request<Row>(`/statutory-config`),
  runs: (page = 0, size = 20) => request<PageResponse<Row>>(`/payroll-runs?page=${page}&size=${size}`),
  createRun: (b: Record<string, unknown>) => post('/payroll-runs', b) as Promise<Row>,
  calculate: (id: string) => post(`/payroll-runs/${id}/calculate`, {}) as Promise<Row>,
  lines: (id: string) => request<Row[]>(`/payroll-runs/${id}/lines`),
  runStatus: (id: string, status: string) => post(`/payroll-runs/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
};

export const benefitsApi = {
  advances: (page = 0, size = 20) => request<PageResponse<Row>>(`/advances?page=${page}&size=${size}`),
  createAdvance: (b: Record<string, unknown>) => post('/advances', b) as Promise<Row>,
  decideAdvance: (id: string, status: string) => post(`/advances/${id}/decide?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  recoverAdvance: (id: string, amount: number) => post(`/advances/${id}/recover`, { amount }) as Promise<Row>,
  reimbursements: (page = 0, size = 20) => request<PageResponse<Row>>(`/reimbursements?page=${page}&size=${size}`),
  createReimbursement: (b: Record<string, unknown>) => post('/reimbursements', b) as Promise<Row>,
  decideReimbursement: (id: string, status: string) => post(`/reimbursements/${id}/decide?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
};

// HRMS Phase 7 — HR/CEO Dashboard + MIS
export const dashboardApi = {
  summary: () => request<Row>(`/hr/dashboard`),
};

// HRMS Phase 8 — Users/Roles, Companies (multi-entity), Audit
export const adminApi = {
  users: () => request<Row[]>(`/admin/users`),
  createUser: (b: Record<string, unknown>) => post('/admin/users', b) as Promise<Row>,
  setUserActive: (id: string, active: boolean) => post(`/admin/users/${id}/active?active=${active}`, {}) as Promise<Row>,
  roles: () => request<string[]>(`/admin/roles`),
  companies: () => request<Row[]>(`/admin/companies`),
  createCompany: (b: Record<string, unknown>) => post('/admin/companies', b) as Promise<Row>,
  audit: (page = 0, size = 50) => request<PageResponse<Row>>(`/admin/audit-logs?page=${page}&size=${size}`),
};

// HRMS Phase 6 — Contractor, Promotion/Transfer, Exit & F&F, Assets, Welfare
export const lifecycleApi = {
  contractors: (page = 0, size = 20) => request<PageResponse<Row>>(`/contractors?page=${page}&size=${size}`),
  createContractor: (b: Record<string, unknown>) => post('/contractors', b) as Promise<Row>,
  contractorStatus: (id: string, status: string) => post(`/contractors/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  promotions: (page = 0, size = 20) => request<PageResponse<Row>>(`/promotion-transfers?page=${page}&size=${size}`),
  createPromotion: (b: Record<string, unknown>) => post('/promotion-transfers', b) as Promise<Row>,
  promotionStatus: (id: string, status: string) => post(`/promotion-transfers/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  exits: (page = 0, size = 20) => request<PageResponse<Row>>(`/exits?page=${page}&size=${size}`),
  createExit: (b: Record<string, unknown>) => post('/exits', b) as Promise<Row>,
  settleExit: (id: string, b: Record<string, unknown>) => post(`/exits/${id}/settle`, b) as Promise<Row>,
  exitStatus: (id: string, status: string) => post(`/exits/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  assets: (page = 0, size = 20) => request<PageResponse<Row>>(`/assets?page=${page}&size=${size}`),
  createAsset: (b: Record<string, unknown>) => post('/assets', b) as Promise<Row>,
  returnAsset: (id: string) => post(`/assets/${id}/return`, {}) as Promise<Row>,
  welfare: (page = 0, size = 20) => request<PageResponse<Row>>(`/welfare?page=${page}&size=${size}`),
  createWelfare: (b: Record<string, unknown>) => post('/welfare', b) as Promise<Row>,
};

// HRMS Phase 5 — Disciplinary, Grievance, POSH, Legal Compliance
export const complianceApi = {
  disciplinary: (page = 0, size = 20) => request<PageResponse<Row>>(`/disciplinary-cases?page=${page}&size=${size}`),
  createDisciplinary: (b: Record<string, unknown>) => post('/disciplinary-cases', b) as Promise<Row>,
  disciplinaryStatus: (id: string, status: string) => post(`/disciplinary-cases/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  grievances: (page = 0, size = 20) => request<PageResponse<Row>>(`/grievances?page=${page}&size=${size}`),
  createGrievance: (b: Record<string, unknown>) => post('/grievances', b) as Promise<Row>,
  resolveGrievance: (id: string, b: Record<string, unknown>) => post(`/grievances/${id}/resolve`, b) as Promise<Row>,
  posh: (page = 0, size = 20) => request<PageResponse<Row>>(`/posh-cases?page=${page}&size=${size}`),
  createPosh: (b: Record<string, unknown>) => post('/posh-cases', b) as Promise<Row>,
  poshStatus: (id: string, status: string) => post(`/posh-cases/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  obligations: (page = 0, size = 50) => request<PageResponse<Row>>(`/compliance-obligations?page=${page}&size=${size}`),
  createObligation: (b: Record<string, unknown>) => post('/compliance-obligations', b) as Promise<Row>,
  obligationStatus: (id: string, status: string) => post(`/compliance-obligations/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
};

// HRMS Phase 4 — Performance, Tasks, Training, Communication
export const peopleApi = {
  kpis: (page = 0, size = 20) => request<PageResponse<Row>>(`/kpi-reviews?page=${page}&size=${size}`),
  createKpi: (b: Record<string, unknown>) => post('/kpi-reviews', b) as Promise<Row>,
  finalizeKpi: (id: string) => post(`/kpi-reviews/${id}/finalize`, {}) as Promise<Row>,
  tasks: (page = 0, size = 20) => request<PageResponse<Row>>(`/hr-tasks?page=${page}&size=${size}`),
  createTask: (b: Record<string, unknown>) => post('/hr-tasks', b) as Promise<Row>,
  taskStatus: (id: string, status: string) => post(`/hr-tasks/${id}/status?status=${encodeURIComponent(status)}`, {}) as Promise<Row>,
  trainings: (page = 0, size = 20) => request<PageResponse<Row>>(`/trainings?page=${page}&size=${size}`),
  createTraining: (b: Record<string, unknown>) => post('/trainings', b) as Promise<Row>,
  completeTraining: (id: string) => post(`/trainings/${id}/complete`, {}) as Promise<Row>,
  comms: (page = 0, size = 20) => request<PageResponse<Row>>(`/communications?page=${page}&size=${size}`),
  createComm: (b: Record<string, unknown>) => post('/communications', b) as Promise<Row>,
};
