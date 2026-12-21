/**
 * Order-history thumbnail data and image selection.
 * This file is presentation-only; it does not read or change payment state.
 */
export interface OrderFirstItem {
  menuId?: number | null;
  itemName?: string | null;
  menuName?: string | null;
  category?: string | null;
  imageUrl?: string | null;
}

export interface MenuImageEntry {
  name: string;
  category: string;
  image: string;
}

export const DEFAULT_ORDER_IMAGE =
  'assets/images/customer-dashboard/order-food-fallback.webp';

function key(value: string | null | undefined): string {
  return (value ?? '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
}

function imageUrl(raw: string | null | undefined, apiBase: string): string | null {
  const value = raw?.trim();
  if (!value || /\.svg(?:[?#]|$)/i.test(value)) return null;
  if (/^https?:\/\//i.test(value)) return value;
  if (value.startsWith('//') || value.includes('..')) return null;
  const path = value.replace(/^\//, '');
  if (path.startsWith('assets/images/')) return path;
  if (path.startsWith('uploads/')) {
    return apiBase.replace(/\/+$/, '') + '/' + path;
  }
  return null;
}

export function orderImageCandidates(
  firstItem: OrderFirstItem | null | undefined,
  menuImages: readonly MenuImageEntry[],
  apiBase: string
): string[] {
  const candidates: string[] = [];
  const add = (raw: string | null | undefined): void => {
    const src = imageUrl(raw, apiBase);
    if (src && src !== DEFAULT_ORDER_IMAGE && !candidates.includes(src)) {
      candidates.push(src);
    }
  };

  if (firstItem) {
    // Match the same catalogue image used in Explore Menu.
    // Prefer the saved dish name; support a subsequently renamed menu item.
    const names = [...new Set([key(firstItem.itemName), key(firstItem.menuName)])].filter(Boolean);
    for (const name of names) {
      const matches = menuImages.filter(entry => key(entry.name) === name);
      const exact = matches.find(entry =>
        key(firstItem.category) && key(entry.category) === key(firstItem.category));
      if (exact) add(exact.image);
      else if (matches.length === 1) add(matches[0].image);
    }
    // If catalogue photos do not exist or fail to load, use the menu's stored URL.
    add(firstItem.imageUrl);
  }

  return [...candidates, DEFAULT_ORDER_IMAGE];
}

export function orderImageAlt(
  firstItem: OrderFirstItem | null | undefined,
  src: string
): string {
  if (src === DEFAULT_ORDER_IMAGE) return 'Default food photo; original dish image unavailable';
  const name = firstItem?.itemName?.trim() || firstItem?.menuName?.trim();
  return name ? name + ' photo' : 'Ordered dish photo';
}
