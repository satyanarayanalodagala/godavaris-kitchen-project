
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { timeout } from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  AdminMenuItem,
  ImportItem,
  ManifestItem,
  MenuCatalogue,
  MenuFields,
  PriceChange
} from '../models/admin-menu.models';

@Injectable({
  providedIn: 'root'
})
export class AdminMenuService {

  private readonly http = inject(HttpClient);

  private readonly url =
    environment.apiBaseUrl.replace(/\/$/, '') +
    '/api/admin/menu-management';

  // ==========================================
  // GET ALL MENU ITEMS
  // ==========================================

  list() {
    return this.http
      .get<MenuCatalogue>(this.url)
      .pipe(timeout(20000));
  }

  // ==========================================
  // CREATE NEW DISH
  // ==========================================

  create(item: MenuFields) {
    return this.http
      .post<AdminMenuItem>(this.url, item)
      .pipe(timeout(30000));
  }

  // ==========================================
  // UPDATE EXISTING DISH
  // ==========================================

  edit(
    id: number,
    expectedUpdatedAt: string,
    item: MenuFields
  ) {
    return this.http
      .put<AdminMenuItem>(
        this.url + '/' + id,
        {
          expectedUpdatedAt,
          item
        }
      )
      .pipe(timeout(30000));
  }

  // ==========================================
  // NEW: SAFE DELETE / DEACTIVATE DISH
  // ==========================================

  deleteDish(
    id: number,
    expectedUpdatedAt: string
  ) {
    return this.http
      .delete<{
        id: number;
        deleted: boolean;
        deactivated: boolean;
        orderReferences: number;
        message: string;
      }>(
        this.url + '/' + id,
        {
          params: {
            expectedUpdatedAt
          }
        }
      )
      .pipe(timeout(30000));
  }

  // ==========================================
  // BULK PRICE UPDATE
  // ==========================================

  prices(items: PriceChange[]) {
    return this.http
      .patch<{ updated: number }>(
        this.url + '/prices',
        { items }
      )
      .pipe(timeout(60000));
  }

  // ==========================================
  // LOAD LOCAL MENU CATALOGUE
  // ==========================================

  manifest() {
    return this.http
      .get<ManifestItem[]>('assets/menu.json')
      .pipe(timeout(15000));
  }

  // ==========================================
  // IMPORT MENU ITEMS
  // ==========================================

  importItems(
    items: ImportItem[],
    publish: boolean
  ) {
    return this.http
      .post<{
        created: number;
        skipped: number;
      }>(
        this.url + '/import',
        {
          items,
          publish
        }
      )
      .pipe(timeout(90000));
  }
}
