
import { CommonModule } from '@angular/common';
import {
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { environment } from '../../../../environments/environment';

import { AdminMenuService } from '../../../core/services/admin-menu.service';

import {
  AdminMenuItem,
  ImportDraft,
  ImportItem,
  ManifestItem,
  MenuCatalogue,
  MenuFields,
  MenuFilter,
  PriceChange
} from '../../../core/models/admin-menu.models';

@Component({
  selector: 'app-admin-menu-management',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],
  templateUrl: './admin-menu-management.component.html',
  styleUrl: './admin-menu-management.component.css'
})
export class AdminMenuManagementComponent implements OnInit {

  private readonly api = inject(AdminMenuService);
  private readonly destroy = inject(DestroyRef);

  readonly catalogue = signal<MenuCatalogue | null>(null);

  readonly loading = signal(false);
  readonly saving = signal(false);

  readonly error = signal('');
  readonly success = signal('');

  private timer?: ReturnType<typeof setTimeout>;

  // ==========================================
  // DELETE DISH STATE
  // ==========================================

  readonly deletingId = signal<number | null>(null);

  // ==========================================
  // FILTERS AND PAGINATION
  // ==========================================

  readonly filter = signal<MenuFilter>('ALL');
  readonly query = signal('');
  readonly category = signal('');
  readonly diet = signal('');
  readonly sort = signal('name');

  readonly page = signal(0);
  readonly size = signal(15);

  readonly rows = computed(
    () => this.catalogue()?.items ?? []
  );

  readonly base = computed(() =>
    this.rows().filter(i =>
      (!this.category() ||
        i.category === this.category()) &&

      (!this.diet() ||
        i.vegetarian === (this.diet() === 'veg')) &&

      (!this.query().trim() ||
        (i.name + ' ' + i.category)
          .toLowerCase()
          .includes(this.query().trim().toLowerCase()))
    )
  );

  // ==========================================
  // TOP SIX SUMMARY CARDS
  // ==========================================

  readonly cards = computed(() => [
    {
      key: 'ALL' as MenuFilter,
      label: 'All dishes',
      icon: '▤',
      tone: 'sage',
      count: this.base().length
    },
    {
      key: 'AVAILABLE' as MenuFilter,
      label: 'Available now',
      icon: '✓',
      tone: 'sage',
      count: this.base().filter(
        i => this.status(i) === 'AVAILABLE'
      ).length
    },
    {
      key: 'UNAVAILABLE' as MenuFilter,
      label: 'Unavailable',
      icon: '◷',
      tone: 'gold',
      count: this.base().filter(
        i => this.status(i) === 'UNAVAILABLE'
      ).length
    },
    {
      key: 'SOLD_OUT' as MenuFilter,
      label: 'Sold out',
      icon: '×',
      tone: 'red',
      count: this.base().filter(
        i => this.status(i) === 'SOLD_OUT'
      ).length
    },
    {
      key: 'INACTIVE' as MenuFilter,
      label: 'Inactive / draft',
      icon: '▣',
      tone: 'peach',
      count: this.base().filter(
        i => this.status(i) === 'INACTIVE'
      ).length
    },
    {
      key: 'FEATURED' as MenuFilter,
      label: 'Featured dishes',
      icon: '★',
      tone: 'gold',
      count: this.base().filter(
        i => i.active && i.featured
      ).length
    }
  ]);

  // ==========================================
  // FILTERING AND SORTING
  // ==========================================

  readonly filtered = computed(() => {

    const f = this.filter();

    return this.base()
      .filter(i =>
        f === 'ALL' ||
        (
          f === 'FEATURED'
            ? i.active && i.featured
            : this.status(i) === f
        )
      )
      .sort((a, b) => {

        switch (this.sort()) {

          case 'price-low':
            return (
              (a.price ?? 0) - (b.price ?? 0) ||
              a.name.localeCompare(b.name)
            );

          case 'price-high':
            return (
              (b.price ?? 0) - (a.price ?? 0) ||
              a.name.localeCompare(b.name)
            );

          case 'popular':
            return (
              this.units(b) - this.units(a) ||
              a.name.localeCompare(b.name)
            );

          case 'newest':
            return b.id - a.id;

          default:
            return a.name.localeCompare(b.name);
        }
      });
  });

  readonly pages = computed(
    () => Math.ceil(
      this.filtered().length / this.size()
    )
  );

  readonly visible = computed(() =>
    this.filtered().slice(
      this.page() * this.size(),
      (this.page() + 1) * this.size()
    )
  );

  // ==========================================
  // ADD AND EDIT DISH
  // ==========================================

  readonly editItem = signal<AdminMenuItem | null>(null);

  form: MenuFields | null = null;

  // ==========================================
  // BULK PRICE MANAGEMENT
  // ==========================================

  readonly priceDrafts =
    signal<Record<string, number | null>>({});

  readonly selected =
    signal<Set<number>>(new Set());

  // ==========================================
  // CATALOGUE IMPORT
  // ==========================================

  readonly importRows =
    signal<ImportDraft[] | null>(null);

  readonly importCategory = signal('');

  readonly importVisible = computed(() =>
    (this.importRows() ?? []).filter(i =>
      !this.importCategory() ||
      i.category === this.importCategory()
    )
  );

  readonly importSelected = computed(() =>
    (this.importRows() ?? []).filter(
      i => i.selected
    )
  );

  readonly importLoading = signal(false);

  importPublish = false;
  importConfirmed = false;

  skipped = 0;

  readonly manifestCount = signal(0);

  readonly images = signal<ManifestItem[]>([]);

  readonly money = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR'
  });

  // ==========================================
  // INITIALIZATION
  // ==========================================

  ngOnInit(): void {

    this.destroy.onDestroy(() => {
      if (this.timer) {
        clearTimeout(this.timer);
      }
    });

    this.refresh();

    this.api.manifest()
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: data => {

          if (Array.isArray(data)) {
            this.images.set(data);
            this.manifestCount.set(data.length);
          }
        },
        error: () => {}
      });
  }

  // ==========================================
  // REFRESH MENU
  // ==========================================

  refresh(): void {

    if (this.loading() || this.saving()) {
      return;
    }

    this.loading.set(true);
    this.error.set('');

    this.api.list()
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.loading.set(false))
      )
      .subscribe({

        next: data => {

          this.catalogue.set(data);

          this.page.set(
            Math.min(
              this.page(),
              Math.max(0, this.pages() - 1)
            )
          );

          this.selected.set(new Set());
          this.priceDrafts.set({});
        },

        error: e => {

          this.catalogue.set(null);

          this.error.set(
            this.message(e, 'Unable to load menu.')
          );
        }
      });
  }

  // ==========================================
  // LABEL AND DELIVERED UNITS
  // ==========================================

  label(s: string): string {

    return s
      .toLowerCase()
      .replace(/_/g, ' ')
      .replace(/\b\w/g, c => c.toUpperCase());
  }

  units(i: AdminMenuItem): number {

    return this.catalogue()
      ?.deliveredUnits[String(i.id)] ?? 0;
  }

  // ==========================================
  // DISH AVAILABILITY STATUS
  // ==========================================

  status(i: AdminMenuItem): MenuFilter {

    if (!i.active) {
      return 'INACTIVE';
    }

    if (i.outOfStock) {
      return 'SOLD_OUT';
    }

    const dt = (
      this.catalogue()?.asOf ?? ''
    ).slice(0, 19);

    const date = dt.slice(0, 10);

    if (
      !i.available ||
      !this.validPrice(i.price) ||

      (
        i.seasonal &&
        (
          !i.seasonStartDate ||
          !i.seasonEndDate ||
          date < i.seasonStartDate ||
          date > i.seasonEndDate
        )
      ) ||

      (
        i.scheduled &&
        (
          !i.scheduleStartDateTime ||
          !i.scheduleEndDateTime ||
          dt < this.dateTime(i.scheduleStartDateTime) ||
          dt > this.dateTime(i.scheduleEndDateTime)
        )
      )
    ) {
      return 'UNAVAILABLE';
    }

    return 'AVAILABLE';
  }

  private dateTime(value: string): string {

    return value.length === 16
      ? value + ':00'
      : value.slice(0, 19);
  }

  // ==========================================
  // FIXED TRACKBY FUNCTION
  // ==========================================

  readonly draftKey = (
    _index: number,
    item: ImportDraft
  ): string => {

    return this.key(item.category, item.name);
  };

  // ==========================================
  // TOP CARD FILTER SELECTION
  // ==========================================

  selectFilter(f: MenuFilter): void {

    this.filter.set(f);
    this.page.set(0);

    requestAnimationFrame(() =>
      document
        .getElementById('menu-list')
        ?.scrollIntoView({
          block: 'start'
        })
    );
  }

  // ==========================================
  // PAGINATION
  // ==========================================

  changePage(p: number): void {

    this.page.set(
      Math.min(
        Math.max(0, p),
        Math.max(0, this.pages() - 1)
      )
    );
  }

  // ==========================================
  // RESET FILTERS
  // ==========================================

  reset(): void {

    this.filter.set('ALL');
    this.query.set('');
    this.category.set('');
    this.diet.set('');
    this.sort.set('name');
    this.page.set(0);
  }

  // ==========================================
  // UNIQUE DISH KEY
  // ==========================================

  private key(
    category: string,
    name: string
  ): string {

    return category + ':' +
      name
        .trim()
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, ' ')
        .trim();
  }

  // ==========================================
  // IMAGE MANAGEMENT
  // ==========================================

  image(i: {
    imageUrl: string | null;
    category: string;
    name: string;
  }): string {

    const url = i.imageUrl?.trim() ?? '';

    if (
      /^\/?assets\/images\/[a-z0-9_./-]+$/i.test(url) &&
      !url.includes('..')
    ) {
      return url.replace(/^\//, '');
    }

    if (
      /^\/?uploads\/[a-z0-9_./-]+$/i.test(url) &&
      !url.includes('..')
    ) {

      return environment.apiBaseUrl
        .replace(/\/$/, '') +
        '/' +
        url.replace(/^\//, '');
    }

    return this.images().find(
      m =>
        this.key(m.category, m.name) ===
        this.key(i.category, i.name)
    )?.image ?? '';
  }

  imageLoaded(event: Event): void {

    (event.target as HTMLImageElement)
      .style.display = '';
  }

  imageError(event: Event): void {

    (event.target as HTMLImageElement)
      .style.display = 'none';
  }

  // ==========================================
  // DEFAULT NEW DISH
  // ==========================================

  private blank(): MenuFields {

    return {
      name: '',
      description: null,
      price: null,
      imageUrl: null,
      category: '',
      spiceLevel: 'MEDIUM',

      ingredients: null,
      allergens: null,
      servingSize: null,

      calories: null,
      preparationTime: null,
      vegetarian: null,

      active: false,
      available: false,
      outOfStock: false,

      signature: false,
      featured: false,
      featuredPriority: 0,

      seasonal: false,
      seasonStartDate: null,
      seasonEndDate: null,

      scheduled: false,
      scheduleStartDateTime: null,
      scheduleEndDateTime: null
    };
  }

  // ==========================================
  // OPEN ADD / EDIT FORM
  // ==========================================

  open(i?: AdminMenuItem): void {

    if (this.saving()) {
      return;
    }

    this.importRows.set(null);

    this.editItem.set(i ?? null);

    this.form = i
      ? { ...i }
      : this.blank();

    this.error.set('');

    requestAnimationFrame(() =>
      document
        .getElementById('menu-editor')
        ?.scrollIntoView({
          block: 'start'
        })
    );
  }

  close(): void {

    if (!this.saving()) {

      this.form = null;
      this.editItem.set(null);
    }
  }

  // ==========================================
  // PRICE VALIDATION
  // ==========================================

  validPrice(
    p: number | null | undefined
  ): p is number {

    return (
      typeof p === 'number' &&
      Number.isFinite(p) &&
      p >= 0.01 &&
      p <= 99999999.99 &&
      Math.abs(
        p * 100 - Math.round(p * 100)
      ) < 0.00001
    );
  }

  // ==========================================
  // SAVE NEW OR UPDATED DISH
  // ==========================================

  save(): void {

    if (!this.form || this.saving()) {
      return;
    }

    const f = {
      ...this.form,
      name: this.form.name.trim()
    };

    if (
      !f.name ||
      f.name.length > 100 ||
      !f.category ||
      !this.validPrice(f.price) ||
      f.vegetarian === null
    ) {

      this.error.set(
        'Enter a name, category, valid price and verified dietary classification.'
      );

      return;
    }

    if (!f.active) {
      f.available = false;
    }

    if (
      f.seasonal &&
      (
        !f.seasonStartDate ||
        !f.seasonEndDate ||
        f.seasonStartDate > f.seasonEndDate
      )
    ) {

      this.error.set(
        'Enter a valid season date range.'
      );

      return;
    }

    if (
      f.scheduled &&
      (
        !f.scheduleStartDateTime ||
        !f.scheduleEndDateTime ||
        f.scheduleStartDateTime >= f.scheduleEndDateTime
      )
    ) {

      this.error.set(
        'Enter a valid schedule.'
      );

      return;
    }

    // Do not send response-only fields
    // from an existing record.

    const {
      id,
      createdAt,
      updatedAt,
      ...payload
    } = f as AdminMenuItem;

    const old = this.editItem();

    this.saving.set(true);
    this.error.set('');

    (
      old
        ? this.api.edit(
            old.id,
            old.updatedAt,
            payload
          )
        : this.api.create(payload)
    )
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: () => {

          this.saving.set(false);

          this.close();

          this.notify(
            old
              ? 'Menu item updated.'
              : 'Menu item created.'
          );

          this.refresh();
        },

        error: e => {

          this.error.set(
            this.message(
              e,
              'Menu item was not saved. Refresh before retrying.'
            )
          );
        }
      });
  }

  // ==========================================
  // NEW: DELETE / DEACTIVATE DISH
  // ==========================================

  deleteDish(item: AdminMenuItem): void {

    if (
      this.saving() ||
      this.loading() ||
      this.importLoading() ||
      this.deletingId() !== null
    ) {
      return;
    }

    const confirmed = window.confirm(
      'Are you sure you want to remove "' +
      item.name +
      '" from the restaurant menu?\n\n' +
      'The server will determine whether this dish ' +
      'can be deleted or must be deactivated ' +
      'to preserve existing records.\n\n' +
      'Click OK to continue or Cancel to keep the dish.'
    );

    if (!confirmed) {
      return;
    }

    this.saving.set(true);
    this.deletingId.set(item.id);
    this.error.set('');
    this.success.set('');

    if (this.timer) {
      clearTimeout(this.timer);
    }

    this.api.deleteDish(
      item.id,
      item.updatedAt
    )
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => {

          this.saving.set(false);
          this.deletingId.set(null);
        })
      )
      .subscribe({

        next: result => {

          this.saving.set(false);
          this.deletingId.set(null);

          // Close the editor if it contains
          // the dish being removed.

          if (this.editItem()?.id === item.id) {

            this.form = null;
            this.editItem.set(null);
          }

          // Close the import panel because
          // the database catalogue has changed.

          this.importRows.set(null);
          this.importConfirmed = false;

          // Remove this dish from selected rows.

          this.selected.update(current => {

            const updated = new Set(current);

            updated.delete(item.id);

            return updated;
          });

          // Remove any unsaved price draft
          // belonging to this dish.

          this.priceDrafts.update(current => {

            const updated = { ...current };

            delete updated[String(item.id)];

            return updated;
          });

          // Display the actual server result.

          if (result.deleted) {

            this.notify(
              result.message ||
              item.name + ' deleted successfully.'
            );

          } else if (result.deactivated) {

            this.notify(
              result.message ||
              item.name + ' deactivated successfully.'
            );

          } else {

            this.refresh();

            this.error.set(
              result.message ||
              'The server did not confirm removal of this dish.'
            );

            return;
          }

          // Refresh menu and all summary cards.

          this.refresh();
        },

        error: e => {

          if (e?.status === 409) {

            this.error.set(
              this.message(
                e,
                'This dish has changed. Refresh the menu before retrying.'
              )
            );

            return;
          }

          if (e?.status === 404) {

            this.error.set(
              this.message(
                e,
                'Dish or delete endpoint not found. Refresh the menu and check the backend.'
              )
            );

            return;
          }

          this.error.set(
            this.message(
              e,
              'Dish removal was not confirmed. Refresh the menu before retrying.'
            )
          );
        }
      });
  }

  // ==========================================
  // CLEAR SELECTED DISHES
  // ==========================================

  clearSelected(): void {

    this.selected.set(new Set());
    this.priceDrafts.set({});
  }

  // ==========================================
  // ACTIVE STATUS CHANGE
  // ==========================================

  onActiveChange(
    f: MenuFields,
    active: boolean
  ): void {

    f.active = active;

    if (!active) {
      f.available = false;
    }
  }

  // ==========================================
  // SELECT DISH
  // ==========================================

  toggleSelected(
    id: number,
    checked: boolean
  ): void {

    this.selected.update(s => {

      const n = new Set(s);

      if (checked) {
        n.add(id);
      } else {
        n.delete(id);
      }

      return n;
    });
  }

  selectPage(checked: boolean): void {

    for (const i of this.visible()) {

      this.toggleSelected(
        i.id,
        checked
      );
    }
  }

  // ==========================================
  // GET AND SET PRICE
  // ==========================================

  getPrice(i: AdminMenuItem): number | null {

    return Object.prototype.hasOwnProperty.call(
      this.priceDrafts(),
      String(i.id)
    )
      ? this.priceDrafts()[String(i.id)]
      : i.price;
  }

  setPrice(
    i: AdminMenuItem,
    price: number | null
  ): void {

    this.priceDrafts.update(d => ({
      ...d,
      [i.id]: price
    }));

    this.toggleSelected(i.id, true);
  }

  // ==========================================
  // SAVE BULK PRICE CHANGES
  // ==========================================

  savePrices(): void {

    if (this.saving()) {
      return;
    }

    const selected = this.rows().filter(
      i => this.selected().has(i.id)
    );

    const changes: PriceChange[] = [];

    for (const i of selected) {

      const p = this.getPrice(i);

      if (!this.validPrice(p)) {

        this.error.set(
          'Every selected price must be positive with at most two decimals.'
        );

        return;
      }

      if (p !== i.price) {

        changes.push({
          id: i.id,
          expectedUpdatedAt: i.updatedAt,
          price: p
        });
      }
    }

    if (!changes.length) {

      this.error.set(
        'Edit at least one selected price first.'
      );

      return;
    }

    if (
      !window.confirm(
        'Save ' +
        changes.length +
        ' price changes? They will affect new carts and checkouts.'
      )
    ) {
      return;
    }

    this.saving.set(true);
    this.error.set('');

    this.api.prices(changes)
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: r => {

          this.saving.set(false);

          this.notify(
            r.updated + ' prices updated.'
          );

          this.refresh();
        },

        error: e => {

          this.error.set(
            this.message(
              e,
              'Prices were not confirmed. Refresh before retrying.'
            )
          );
        }
      });
  }

  // ==========================================
  // OPEN CATALOGUE IMPORT
  // ==========================================

  openImport(): void {

    if (
      this.saving() ||
      this.loading() ||
      this.importLoading() ||
      !this.catalogue()
    ) {
      return;
    }

    this.close();

    this.importLoading.set(true);
    this.error.set('');

    this.importPublish = false;
    this.importConfirmed = false;

    this.importCategory.set('');

    this.api.manifest()
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() =>
          this.importLoading.set(false)
        )
      )
      .subscribe({

        next: items => {

          if (!Array.isArray(items)) {

            this.error.set(
              'Invalid menu.json.'
            );

            return;
          }

          const known = new Set(
            this.rows().map(
              i => this.key(i.category, i.name)
            )
          );

          const seen = new Set<string>();

          const drafts: ImportDraft[] = [];

          this.skipped = 0;

          for (const i of items) {

            if (
              !i ||
              typeof i.name !== 'string' ||
              typeof i.category !== 'string' ||
              typeof i.image !== 'string' ||
              !this.catalogue()
                ?.categories.includes(i.category) ||
              !i.image.startsWith(
                'assets/images/menu/'
              )
            ) {
              continue;
            }

            const k = this.key(
              i.category,
              i.name
            );

            if (
              known.has(k) ||
              seen.has(k)
            ) {

              this.skipped++;

              continue;
            }

            seen.add(k);

            drafts.push({
              name: this.label(i.name),
              category: i.category,
              imageUrl: i.image,

              price: this.validPrice(i.price)
                ? i.price
                : null,

              vegetarian: null,
              selected: false
            });
          }

          this.importRows.set(drafts);

          requestAnimationFrame(() =>
            document
              .getElementById('menu-import')
              ?.scrollIntoView({
                block: 'start'
              })
          );
        },

        error: e => {

          this.error.set(
            this.message(
              e,
              'Unable to read assets/menu.json.'
            )
          );
        }
      });
  }

  // ==========================================
  // UPDATE IMPORT DRAFT
  // ==========================================

  changeDraft(
    i: ImportDraft,
    field: 'selected' | 'price' | 'vegetarian',
    value: boolean | number | null
  ): void {

    this.importRows.update(rows =>
      rows?.map(r =>
        r === i
          ? {
              ...r,
              [field]: value
            }
          : r
      ) ?? null
    );

    this.importConfirmed = false;
  }

  // ==========================================
  // SELECT IMPORT DISHES
  // ==========================================

  selectImportPage(checked: boolean): void {

    const shown = new Set(
      this.importVisible()
    );

    this.importRows.update(rows =>
      rows?.map(r =>
        shown.has(r)
          ? {
              ...r,
              selected: checked
            }
          : r
      ) ?? null
    );

    this.importConfirmed = false;
  }

  // ==========================================
  // DIETARY CLASSIFICATION
  // ==========================================

  classifySelectedShown(
    vegetarian: boolean
  ): void {

    const shown = new Set(
      this.importVisible().filter(
        i => i.selected
      )
    );

    if (
      !shown.size ||
      !window.confirm(
        'Mark ' +
        shown.size +
        ' selected shown dishes as ' +
        (
          vegetarian
            ? 'vegetarian'
            : 'non-vegetarian'
        ) +
        '? Confirm their recipes first.'
      )
    ) {
      return;
    }

    this.importRows.update(rows =>
      rows?.map(r =>
        shown.has(r)
          ? {
              ...r,
              vegetarian
            }
          : r
      ) ?? null
    );

    this.importConfirmed = false;
  }

  // ==========================================
  // CLOSE IMPORT PANEL
  // ==========================================

  closeImport(): void {

    if (!this.saving()) {

      this.importRows.set(null);
    }
  }

  // ==========================================
  // IMPORT SELECTED DISHES INTO MYSQL
  // ==========================================

  commitImport(): void {

    const chosen = this.importSelected();

    if (
      !chosen.length ||
      this.saving()
    ) {
      return;
    }

    if (!this.importConfirmed) {

      this.error.set(
        'Confirm that the selected prices and dietary classifications have been reviewed.'
      );

      return;
    }

    const payload: ImportItem[] = [];

    for (const d of chosen) {

      if (
        !this.validPrice(d.price) ||
        d.vegetarian === null
      ) {

        this.error.set(
          'Set a valid price and verified diet for ' +
          d.name +
          '.'
        );

        return;
      }

      payload.push({
        name: d.name,
        category: d.category,
        imageUrl: d.imageUrl,
        price: d.price,
        vegetarian: d.vegetarian
      });
    }

    this.saving.set(true);
    this.error.set('');

    this.api.importItems(
      payload,
      this.importPublish
    )
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: r => {

          this.saving.set(false);

          this.importRows.set(null);

          this.notify(
            r.created +
            ' dishes imported; ' +
            r.skipped +
            ' duplicates skipped.'
          );

          this.refresh();
        },

        error: e => {

          this.error.set(
            this.message(
              e,
              'Import was not confirmed. Refresh before retrying.'
            )
          );
        }
      });
  }

  // ==========================================
  // SUCCESS NOTIFICATION - 5 SECONDS
  // ==========================================

  private notify(message: string): void {

    if (this.timer) {

      clearTimeout(this.timer);
    }

    this.success.set(message);

    this.timer = setTimeout(() => {

      this.success.set('');

    }, 5000);
  }

  // ==========================================
  // ERROR MESSAGE HANDLING
  // ==========================================

  private message(
    e: any,
    fallback: string
  ): string {

    if (
      e?.status === 401 ||
      e?.status === 403
    ) {

      return 'Administrator authentication required.';
    }

    return typeof e?.error?.message === 'string'
      ? e.error.message
      : fallback;
  }
}
