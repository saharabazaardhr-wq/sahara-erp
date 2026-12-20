// Order portal API client — read catalogue + availability (Blueprint §4.17).
import { getToken } from './token';

const BASE = process.env.NEXT_PUBLIC_ERP_API_URL ?? '/api/v1';

export interface PageResponse<T> { content: T[]; totalElements: number; }
export interface Product { id: string; sku: string; name: string; sellingPrice: number | null; mrp: number | null; baseUomId: string; status: string; }
export interface Availability { productId: string; availableToSell: number; }
export interface OrderResponse { id: string; documentNo: string; status: string; totalAmount: number; }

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
  return res.json() as Promise<T>;
}

export const catalogueApi = {
  list: (q = '', page = 0, size = 24) =>
    request<PageResponse<Product>>(`/products?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  availability: (productId: string) =>
    request<Availability>(`/inventory/availability?productId=${productId}`),
};

export const ordersApi = {
  create: (body: Record<string, unknown>) =>
    request<OrderResponse>('/orders', { method: 'POST', body: JSON.stringify(body) }),
};
