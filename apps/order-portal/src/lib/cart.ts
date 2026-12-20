// Client-side cart kept in localStorage (scaffold). Order submission will post
// to the Orders service once the Phase-2 orders module (§4.17) is built.
export interface CartItem { productId: string; uomId: string; sku: string; name: string; price: number; qty: number; }
const KEY = 'sahara_portal_cart';

export function getCart(): CartItem[] {
  if (typeof window === 'undefined') return [];
  try { return JSON.parse(window.localStorage.getItem(KEY) ?? '[]'); } catch { return []; }
}
export function saveCart(items: CartItem[]) {
  if (typeof window !== 'undefined') window.localStorage.setItem(KEY, JSON.stringify(items));
}
export function addToCart(item: CartItem) {
  const items = getCart();
  const existing = items.find((i) => i.productId === item.productId);
  if (existing) existing.qty += item.qty; else items.push(item);
  saveCart(items);
  return items;
}
export function cartTotal(items: CartItem[]) {
  return items.reduce((s, i) => s + i.price * i.qty, 0);
}
