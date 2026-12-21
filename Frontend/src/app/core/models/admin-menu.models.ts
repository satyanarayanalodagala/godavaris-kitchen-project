
export interface MenuFields {
  name: string;
  description: string | null;
  price: number | null;

  imageUrl: string | null;
  category: string;
  spiceLevel: string;

  ingredients: string | null;
  allergens: string | null;
  servingSize: string | null;

  calories: number | null;
  preparationTime: number | null;
  vegetarian: boolean | null;

  active: boolean;
  available: boolean;
  outOfStock: boolean;

  signature: boolean;
  featured: boolean;
  featuredPriority: number;

  seasonal: boolean;
  seasonStartDate: string | null;
  seasonEndDate: string | null;

  scheduled: boolean;
  scheduleStartDateTime: string | null;
  scheduleEndDateTime: string | null;
}

// ==========================================
// ADMIN MENU ITEM
// ==========================================

export interface AdminMenuItem extends MenuFields {
  id: number;
  updatedAt: string;
  createdAt: string;
}

// ==========================================
// MENU CATALOGUE
// ==========================================

export interface MenuCatalogue {
  items: AdminMenuItem[];
  categories: string[];
  spiceLevels: string[];
  deliveredUnits: Record<string, number>;
  asOf: string;
}

// ==========================================
// MENU STATUS FILTERS
// ==========================================

export type MenuFilter =
  | 'ALL'
  | 'AVAILABLE'
  | 'UNAVAILABLE'
  | 'SOLD_OUT'
  | 'INACTIVE'
  | 'FEATURED';

// ==========================================
// BULK PRICE UPDATE
// ==========================================

export interface PriceChange {
  id: number;
  expectedUpdatedAt: string;
  price: number;
}

// ==========================================
// LOCAL MENU CATALOGUE
// ==========================================

export interface ManifestItem {
  name: string;
  category: string;
  image: string;
  price: number;
}

// ==========================================
// IMPORT MENU ITEM
// ==========================================

export interface ImportItem {
  name: string;
  category: string;
  imageUrl: string;
  price: number;
  vegetarian: boolean;
}

// ==========================================
// IMPORT DRAFT
// ==========================================

export interface ImportDraft {
  name: string;
  category: string;
  imageUrl: string;
  price: number | null;
  vegetarian: boolean | null;
  selected: boolean;
}
