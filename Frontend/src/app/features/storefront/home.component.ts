import { Component, OnInit, AfterViewInit, OnDestroy, HostListener, computed, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { timeout } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';

interface CategoryTile {
  name: string;
  keys: string[];
  image: string;
}

interface PublicMenuItem {
  id: number;
  name: string;
  description?: string;
  price: number;
  imageUrl?: string;
  category: string;
  vegetarian?: boolean | null;
  signature?: boolean;
  featured?: boolean;
  featuredPriority?: number;
  available?: boolean;
  outOfStock?: boolean;
  active?: boolean;
}

interface PublicMenuResponse {
  success: boolean;
  data: PublicMenuItem[];
}

interface GalleryCard {
  label: string;
  image: string;
  caption?: string;
  illustrative?: boolean;
}

interface TestimonialCard {
  quote: string;
  author: string;
  rating: number;
  initials: string;
}

interface OccasionCard {
  title: string;
  desc: string;
  image: string;
  action: string;
  destination: string;
  icon: string;
}

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="gk-four-screens" [style.--gk-anchor-offset]="headerOffset() + 'px'">
        <!-- One persistent header for all public home sections. -->
        <header id="gk-public-header" class="gk-top-code-bar" [class.gk-top-sticky]="headerScrolled()" aria-label="Primary Header">
          <a href="#home" class="gk-code-logo-btn" aria-label="Godavari's Kitchen Home">
            <span class="gk-sticky-brand">
              <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M9 27H39C38 36 32 40 24 40S10 36 9 27ZM20 21C10 13 23 13 19 5M28 21C19 12 33 13 29 5M13 43H35"/>
              </svg>
              <span>{{ fullBrandName() }}</span>
            </span>
          </a>

          <nav class="gk-code-nav-btns" aria-label="Main Navigation">
            <a href="#home" class="gk-nav-pill" [class.active]="activeSection() === 'home'" [attr.aria-current]="activeSection() === 'home' ? 'location' : null">HOME</a>
            <a href="#menu" class="gk-nav-pill" [class.active]="activeSection() === 'menu'" [attr.aria-current]="activeSection() === 'menu' ? 'location' : null">MENU</a>
            <a href="#services" class="gk-nav-pill" [class.active]="activeSection() === 'services'" [attr.aria-current]="activeSection() === 'services' ? 'location' : null">SERVICES</a>
            <a href="#about" class="gk-nav-pill" [class.active]="activeSection() === 'about'" [attr.aria-current]="activeSection() === 'about' ? 'location' : null">ABOUT US</a>
            <a href="#contact" class="gk-nav-pill" [class.active]="activeSection() === 'contact'" [attr.aria-current]="activeSection() === 'contact' ? 'location' : null">CONTACT US</a>
            <a routerLink="/login" class="gk-nav-pill">CUSTOMER</a>
            <a routerLink="/portal/login" class="gk-nav-pill">STAFF</a>
          </nav>

          <div class="gk-code-tool-btns">
            <!-- Compact search: opens to the left of the search icon -->
            <div *ngIf="searchOpen()" class="gk-inline-search">
              <input
                type="search"
                [ngModel]="searchQuery()"
                (ngModelChange)="updateMenuSearch($event)"
                (keydown.enter)="openMenuSearch()"
                (keydown.escape)="toggleSearch()"
                placeholder="Search dishes..."
                aria-label="Search dishes"
                autocomplete="off"
              />
            </div>

            <button
              type="button"
              class="gk-code-icon-btn"
              [class.search-active]="searchOpen()"
              [attr.aria-expanded]="searchOpen()"
              [attr.aria-label]="searchOpen() ? 'Close search' : 'Search Menu'"
              (click)="toggleSearch()"
              (keydown.escape)="searchOpen() && toggleSearch()"
            >
              <svg *ngIf="!searchOpen()" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="11" cy="11" r="7" />
                <path d="m20 20-3.5-3.5" />
              </svg>
              <svg *ngIf="searchOpen()" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            </button>
            <a routerLink="/login" class="gk-code-icon-btn" aria-label="Cart">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <circle cx="9" cy="20" r="1.5" />
                <circle cx="18" cy="20" r="1.5" />
                <path d="M3 4h2l2.4 11.2a1 1 0 0 0 1 .8h9.8a1 1 0 0 0 1-.8L21 7H6" />
              </svg>
            </a>
          </div>
        </header>

      <!-- ==================== SCREEN 1: FULL HERO IMAGE + TOP & CTA CONTROLS ==================== -->
      <section id="home" class="gk-screen-1-showcase">
        <img
          class="gk-hero-full-img"
          src="/images/hero-godavari.png"
          alt="Godavari's Kitchen — Where Every Craving Finds a Flavor"
        />

        <!-- Live interactive action buttons positioned in the open space below the tagline -->
        <div class="gk-hero-cta-zone">
          <a routerLink="/login" class="gk-btn-amber">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="3" y="5" width="18" height="16" rx="2" />
              <path d="M16 3v4M8 3v4M3 10h18" />
            </svg>
            RESERVE TABLE
          </a>
          <a href="#menu" class="gk-btn-glass">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="7" cy="18" r="2" />
              <circle cx="17" cy="18" r="2" />
              <path d="M5 18H3v-4l3-4h6v8M12 10h4l3 4v4h-1" />
            </svg>
            ORDER ONLINE
          </a>
        </div>
      </section>

      <!-- ==================== SCREEN 2: EXPLORE OUR MENU + CHEF'S PICKS ==================== -->
      <section id="menu" class="gk-screen gk-screen-2">
        <svg class="gk-wm-leaves-tl" viewBox="0 0 180 180" fill="none" aria-hidden="true">
          <path d="M12 150C40 100 85 65 145 35M55 110c-22-8-34-24-32-44 20 2 35 16 32 44ZM90 82c12-22 30-32 50-26-6 20-24 30-50 26ZM42 132c18 14 38 14 54 2-14-16-34-18-54-2Z" stroke="#d5c39c" stroke-width="1.5" />
        </svg>
        <svg class="gk-wm-bridge-tr" viewBox="0 0 320 140" fill="none" aria-hidden="true">
          <path d="M0 95h320M20 95c25-42 55-42 80 0M100 95c25-42 55-42 80 0M180 95c25-42 55-42 80 0M260 95c20-35 42-35 60 0" stroke="#d5c39c" stroke-width="1.4" />
          <path d="M20 95v32M100 95v32M180 95v32M260 95v32M0 112h320" stroke="#d5c39c" stroke-width="1.2" />
        </svg>

        <div class="gk-container gk-s2-inner">
          <div class="gk-center">
            <div class="gk-title-flourish">
              <span class="gk-wing"></span>
              <span class="gk-diamond">✦</span>
              <h2>Explore Our <span>Menu</span></h2>
              <span class="gk-diamond">✦</span>
              <span class="gk-wing"></span>
            </div>
            <p class="gk-subtext">
              Delicious choices for every craving.
              <span *ngIf="selectedCategory()"> — Selected: <strong>{{ selectedCategory() }}</strong></span>
            </p>
          </div>

          <div class="gk-cat-grid">
            <button
              type="button"
              class="gk-cat-card"
              [class.selected]="selectedCategory() === cat.name"
              *ngFor="let cat of categories()"
              [attr.aria-pressed]="selectedCategory() === cat.name"
              (click)="toggleCategory(cat.name)"
            >
              <div class="gk-cat-img-wrap">
                <img [src]="cat.image" [alt]="cat.name" loading="lazy" />
              </div>
              <div class="gk-cat-bar">
                <div class="gk-cat-badge">
                  <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#d98a1c" stroke-width="1.8">
                    <circle cx="12" cy="13" r="6" />
                    <path d="M5 19h14M12 5v2" />
                  </svg>
                </div>
                <div class="gk-cat-meta">
                  <strong>{{ cat.name }}</strong>
                  <span>{{ categoryCountLabel(cat) }}</span>
                </div>
              </div>
            </button>
          </div>

          <div class="gk-view-menu-row">
            <span class="gk-wing-short"></span>
            <span class="gk-diamond-sm">❖</span>
            <button type="button" class="gk-btn-amber gk-view-menu-btn"
              (click)="toggleFullMenu()" [attr.aria-expanded]="fullMenuOpen()">
              {{ fullMenuOpen() && !selectedCategory() && !searchQuery().trim() ? "SHOW CHEF'S PICKS" : 'VIEW FULL MENU' }}
              <span class="gk-arrow">→</span>
            </button>
            <span class="gk-diamond-sm">❖</span>
            <span class="gk-wing-short"></span>
          </div>

          <div class="gk-chef-box">
            <div class="gk-chef-pill-wrap">
              <div class="gk-chef-pill">
                <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="#d98a1c" stroke-width="2">
                  <path d="M6 13.87A4 4 0 0 1 7.41 6a5 5 0 0 1 9.18 0A4 4 0 0 1 18 13.87V19H6Z" />
                </svg>
                <span>{{ menuPanelTitle() }}</span>
              </div>
            </div>

            <div class="gk-menu-toolbar" *ngIf="fullMenuOpen() || selectedCategory() || searchQuery().trim()">
              <input type="search" aria-label="Filter menu dishes" placeholder="Search dishes..."
                [ngModel]="searchQuery()" (ngModelChange)="updateMenuSearch($event, false)" />
              <label class="gk-menu-filter">
                <span class="gk-menu-filter-label">Food type</span>
                <select aria-label="Food type" [ngModel]="foodType()" (ngModelChange)="setFoodType($event)">
                  <option value="all">All dishes</option>
                  <option value="veg">Vegetarian</option>
                  <option value="nonveg">Non-vegetarian</option>
                </select>
              </label>
              <button type="button" class="gk-menu-secondary" (click)="clearMenuFilters()">Clear filters</button>
            </div>

            <div *ngIf="menuLoading()" class="gk-menu-status" role="status">
              Loading available menu items…
            </div>
            <div *ngIf="menuError() && !menuLoading()" class="gk-menu-status" role="alert">
              {{ menuError() }}
              <button type="button" class="gk-menu-secondary" (click)="loadPublicMenu()">Retry</button>
            </div>

            <ng-container *ngIf="!menuLoading() && !menuError()">
              <div *ngIf="!filteredMenuItems().length" class="gk-menu-status" role="status">
                {{ selectedCategory() || fullMenuOpen() || searchQuery().trim()
                  ? 'No available dishes match your selection.'
                  : 'No chef recommendations available right now.' }}
                <button type="button" class="gk-menu-secondary" (click)="showFullMenu()">Browse all dishes</button>
              </div>

              <button *ngIf="menuPageCount() > 1" type="button" class="gk-round-arrow left"
                [disabled]="chefOffset() === 0" (click)="prevChef()" aria-label="Previous dishes">‹</button>
              <button *ngIf="menuPageCount() > 1" type="button" class="gk-round-arrow right"
                [disabled]="chefOffset() >= menuPageCount() - 1" (click)="nextChef()" aria-label="Next dishes">›</button>

              <div class="gk-chef-grid" *ngIf="filteredMenuItems().length">
                <div class="gk-chef-card" *ngFor="let item of visibleChefPicks()">
                  <img *ngIf="item.imageUrl && !brokenMenuImages().has(item.id); else menuImagePlaceholder"
                    [src]="item.imageUrl" [alt]="item.name" loading="lazy" (error)="markMenuImageBroken(item.id)" />
                  <ng-template #menuImagePlaceholder>
                    <span class="gk-menu-image-placeholder" aria-hidden="true">🍴</span>
                  </ng-template>
                  <div class="gk-chef-info">
                    <div class="gk-menu-dish-heading">
                      <span *ngIf="item.vegetarian !== null && item.vegetarian !== undefined"
                        class="gk-food-dot" [class.nonveg]="item.vegetarian === false"
                        [attr.aria-label]="item.vegetarian ? 'Vegetarian' : 'Non-vegetarian'"
                        [attr.title]="item.vegetarian ? 'Vegetarian' : 'Non-vegetarian'"></span>
                      <strong>{{ item.name }}</strong>
                    </div>
                    <p>{{ item.description || menuCategoryLabel(item.category) }}</p>
                    <span class="gk-chef-price">₹{{ item.price | number:'1.2-2' }}</span>
                  </div>
                </div>
              </div>
              <div *ngIf="filteredMenuItems().length" class="gk-menu-page-info" aria-live="polite">
                {{ chefOffset() * 4 + 1 }}–{{ menuPageEnd() }} of {{ filteredMenuItems().length }} dishes
              </div>
              <div class="gk-menu-order-link" *ngIf="filteredMenuItems().length">
                <a routerLink="/login" class="gk-btn-amber">SIGN IN TO ORDER →</a>
              </div>
            </ng-container>
          </div>
        </div>
      </section>

      <!-- ==================== SCREEN 3: ABOUT US + GALLERY ==================== -->
      <section id="about" class="gk-screen gk-screen-3">
        <div class="gk-s3-top">
          <div class="gk-container gk-about-grid">
            <div class="gk-about-left">
              <div class="gk-kicker-row">
                <span class="gk-wing-sm"></span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-kicker">OUR STORY</span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-wing-sm"></span>
              </div>

              <h2 class="gk-about-title">
                About <span>{{ fullBrandName() }}</span>
              </h2>

              <div class="gk-diamond-divider">
                <span></span>
                <i>❖</i>
                <span></span>
              </div>

              <p class="gk-about-copy">{{ aboutText() }}</p>

              <div class="gk-four-pillars">
                <div class="gk-mini-pillar" *ngFor="let mp of storyPillars">
                  <div class="gk-circle-badge">
                    <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#d98a1c" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path [attr.d]="mp.icon" />
                    </svg>
                  </div>
                  <strong>{{ mp.title }}</strong>
                  <p>{{ mp.desc }}</p>
                </div>
              </div>

              <button type="button" class="gk-btn-dark" (click)="aboutExpanded.set(!aboutExpanded())"
                [attr.aria-expanded]="aboutExpanded()" aria-controls="gk-about-details">
                {{ aboutExpanded() ? 'SHOW LESS' : 'LEARN MORE ABOUT US' }} <span>{{ aboutExpanded() ? '↑' : '→' }}</span>
              </button>
              <div id="gk-about-details" *ngIf="aboutExpanded()" class="gk-about-details">
                <h3>{{ aboutHeading() || 'Our Approach' }}</h3>
                <p *ngIf="missionStatement(); else aboutMission">{{ missionStatement() }}</p>
                <ng-template #aboutMission><p>Explore the Andhra specialties and diverse cuisines on our menu, and discover the spaces and food that inspire our restaurant.</p></ng-template>
                <p *ngIf="establishedYear()">Established in {{ establishedYear() }}</p>
                <a href="#menu" class="gk-text-link">Explore our menu →</a>
                <a href="#gallery" class="gk-text-link">Explore our gallery →</a>
              </div>
            </div>

            <div class="gk-about-right">
              <div class="gk-about-frame">
                <img
                  [src]="aboutImage()"
                  [alt]="aboutImage() === defaultAboutImage ? 'Illustrative restaurant dining image' : 'Restaurant dining image'"
                  (error)="handleAboutImageError($event)"
                />
              </div>
              <p *ngIf="aboutImage() === defaultAboutImage" class="gk-photo-note">Illustrative dining image</p>
            </div>
          </div>
        </div>

        <div id="gallery" class="gk-s3-gallery">
          <div class="gk-container">
            <div class="gk-kicker-row gk-center">
              <span class="gk-wing-sm"></span>
              <span class="gk-diamond-sm">✦</span>
              <span class="gk-kicker">GALLERY</span>
              <span class="gk-diamond-sm">✦</span>
              <span class="gk-wing-sm"></span>
            </div>
            <div class="gk-title-flourish gk-gallery-heading">
              <span class="gk-wing"></span>
              <h3>A Glimpse of Our World</h3>
              <span class="gk-wing"></span>
            </div>

            <p class="gk-photo-note gk-center" *ngIf="galleryIllustrative()">Illustrative gallery · Click any image to enlarge</p>
            <p class="gk-photo-note gk-center" *ngIf="!galleryIllustrative()">Click any image to enlarge · Inspiration photos are marked</p>
            <div class="gk-gallery-carousel">
              <button *ngIf="galleryItems().length > 1" type="button" class="gk-round-arrow left" (click)="prevGallery()" aria-label="Previous gallery photo">‹</button>
              <button *ngIf="galleryItems().length > 1" type="button" class="gk-round-arrow right" (click)="nextGallery()" aria-label="Next gallery photo">›</button>

              <div class="gk-gallery-grid">
                <button type="button" class="gk-gallery-card" *ngFor="let g of visibleGallery()" (click)="openGallery(g, galleryDialog)" [attr.aria-label]="'Enlarge ' + g.label">
                  <img [src]="g.image" [alt]="g.label" loading="lazy" (error)="useGalleryPlaceholder($event)" />
                  <div class="gk-gallery-caption">
                    <span>{{ g.label }}</span>
                    <small *ngIf="g.illustrative">Illustrative</small>
                  </div>
                </button>
              </div>
            </div>

            <dialog #galleryDialog class="gk-public-dialog gk-gallery-dialog" aria-labelledby="gk-gallery-dialog-title"
              (click)="closeOnBackdrop($event, galleryDialog)" (close)="previewImage.set(null)"
              (keydown.arrowleft)="moveGalleryPreview(-1)" (keydown.arrowright)="moveGalleryPreview(1)">
              <ng-container *ngIf="previewImage() as photo">
                <div class="gk-dialog-header">
                  <h3 id="gk-gallery-dialog-title">{{ photo.label }}</h3>
                  <button type="button" class="gk-dialog-close" (click)="galleryDialog.close()" aria-label="Close image">×</button>
                </div>
                <img class="gk-gallery-enlarged" [src]="photo.image" [alt]="photo.label" (error)="useGalleryPlaceholder($event)" />
                <p *ngIf="photo.caption">{{ photo.caption }}</p>
                <div class="gk-dialog-nav" *ngIf="galleryItems().length > 1">
                  <button type="button" class="gk-menu-secondary" (click)="moveGalleryPreview(-1)">‹ Previous</button>
                  <span>{{ previewPosition() }} / {{ galleryItems().length }}</span>
                  <button type="button" class="gk-menu-secondary" (click)="moveGalleryPreview(1)">Next ›</button>
                </div>
              </ng-container>
            </dialog>
          </div>
        </div>
      </section>

      <!-- ==================== SCREEN 4: TESTIMONIALS, SERVICES, MAP & FOOTER ==================== -->
      <section id="services" class="gk-screen gk-screen-4">
        <div class="gk-s4-main">
          <div class="gk-container gk-ts-grid">
            <div>
              <div class="gk-kicker-row gk-center">
                <span class="gk-wing-sm"></span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-kicker">CUSTOMER REVIEWS</span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-wing-sm"></span>
              </div>
              <h2 class="gk-section-h2 gk-center">What Our <span>Guests Say</span></h2>
              <p class="gk-subtext-sm gk-center" aria-live="polite">
                <ng-container *ngIf="testimonials().length; else reviewPreviewSummary">
                  {{ reviewAverage() === null ? '' : (reviewAverage() | number:'1.1-1') + ' ★ · ' }}{{ reviewCount() }} approved reviews
                </ng-container>
                <ng-template #reviewPreviewSummary>
                  {{ reviewsLoading() ? 'Loading customer reviews…' : 'Sample reviews · Illustrative examples, not customer submissions' }}
                </ng-template>
              </p>

              <div class="gk-reviews-grid">
                <article class="gk-review-card" *ngFor="let rev of displayedReviews()">
                  <div class="gk-quote-mark">“</div>
                  <p class="gk-review-text">{{ rev.quote }}</p>
                  <div class="gk-stars" [attr.aria-label]="rev.rating + ' out of 5 stars'">{{ ratingStars(rev.rating) }}</div>
                  <div class="gk-reviewer-row">
                    <span class="gk-review-initials" aria-hidden="true">{{ rev.initials }}</span>
                    <div>
                      <strong>{{ rev.author }}</strong>
                      <span>{{ testimonials().length ? 'Customer review' : 'Sample review' }}</span>
                    </div>
                  </div>
                </article>
              </div>
            </div>

            <div>
              <div class="gk-kicker-row gk-center">
                <span class="gk-wing-sm"></span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-kicker">OUR SERVICES</span>
                <span class="gk-diamond-sm">✦</span>
                <span class="gk-wing-sm"></span>
              </div>
              <h2 class="gk-section-h2 gk-center">For Every <span>Occasion</span></h2>

              <div class="gk-occasions-grid">
                <div class="gk-occasion-card" *ngFor="let occ of occasions">
                  <div class="gk-occasion-img">
                    <img [src]="occ.image" [alt]="occ.title" loading="lazy" />
                  </div>
                  <div class="gk-occasion-body">
                    <div class="gk-occasion-badge">
                      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="#d98a1c" stroke-width="1.8">
                        <path [attr.d]="occ.icon" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                    </div>
                    <strong>{{ occ.title }}</strong>
                    <p>{{ occ.desc }}</p>
                    <a *ngIf="occ.destination === '/login'; else serviceAnchor" [routerLink]="occ.destination" class="gk-service-link">{{ occ.action }} →</a>
                    <ng-template #serviceAnchor><a [href]="occ.destination" class="gk-service-link">{{ occ.action }} →</a></ng-template>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div id="contact" class="gk-container gk-map-contact-row">
            <div class="gk-map-card">
              <iframe
                *ngIf="safeMapUrl()"
                [src]="safeMapUrl()!"
                title="Godavari Bridge landmark map"
                loading="lazy"
                referrerpolicy="no-referrer-when-downgrade"
              ></iframe>
              <div *ngIf="!safeMapUrl()" class="gk-map-art gk-map-neutral">
                <strong>Our Location</strong>
                <span>{{ contactAddress() || 'Location details not available' }}</span>
              </div>
              <a *ngIf="directionsUrl()"
                [href]="directionsUrl()"
                target="_blank"
                rel="noopener noreferrer"
                class="gk-directions-btn"
              >
                GET DIRECTIONS
              </a>
            </div>

            <div class="gk-info-col">
              <div class="gk-circle-badge-sm">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="#d98a1c" stroke-width="1.8">
                  <circle cx="12" cy="12" r="8" />
                  <path d="M12 8v4l3 2" />
                </svg>
              </div>
              <h4>Opening Hours</h4>
              <p *ngFor="let h of openingHours()">{{ h }}</p>
              <p *ngIf="!openingHours().length">Opening hours not available.</p>
              <p class="gk-hours-note">Open all 7 days</p>
            </div>

            <div class="gk-info-col">
              <div class="gk-circle-badge-sm">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="#d98a1c" stroke-width="1.8">
                  <path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.12.96.36 1.9.7 2.81a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.91.34 1.85.58 2.81.7A2 2 0 0 1 22 16.92Z" />
                </svg>
              </div>
              <h4>Contact Us</h4>
              <p class="gk-contact-name">Satyanarayana Lodagala</p>
              <p *ngIf="contactPhone()">{{ contactPhone() }}</p>
              <p *ngIf="secondaryPhone()">{{ secondaryPhone() }}</p>
              <p class="gk-hours-note">Mobile numbers</p>
              <p *ngIf="contactEmail()"><a [href]="'mailto:' + contactEmail()">{{ contactEmail() }}</a></p>
              <p *ngIf="!contactPhone() && !contactEmail() && !secondaryPhone()">Contact details not available.</p>
            </div>

            <div class="gk-info-col">
              <div class="gk-circle-badge-sm">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="#d98a1c" stroke-width="1.8">
                  <path d="M12 21s-6-5.35-6-10a6 6 0 0 1 12 0c0 4.65-6 10-6 10Z" />
                  <circle cx="12" cy="11" r="2" />
                </svg>
              </div>
              <h4>Our Location</h4>
              <p>{{ contactAddress() || 'Address not available.' }}</p>
              <p class="gk-hours-note">Landmark location</p>
            </div>

            <div class="gk-info-col">
              <div class="gk-circle-badge-sm">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="#d98a1c" stroke-width="1.8">
                  <circle cx="18" cy="5" r="3" />
                  <circle cx="6" cy="12" r="3" />
                  <circle cx="18" cy="19" r="3" />
                  <path d="m8.59 13.51 6.83 3.98M15.41 6.51l-6.82 3.98" />
                </svg>
              </div>
              <h4>Follow Us</h4>
              <div class="gk-socials">
                <a *ngFor="let social of socialLinks()" [href]="social.profileUrl" [attr.aria-label]="socialLabel(social.platform)" [attr.title]="socialLabel(social.platform)" target="_blank" rel="noopener noreferrer"><span aria-hidden="true" class="gk-social-symbol">{{ socialIcon(social.platform) }}</span><span>{{ socialLabel(social.platform) }}</span></a>
              </div>
              <p *ngIf="!socialLinks().length">Social links not available.</p>
              <p>Stay connected for updates &amp; offers!</p>
            </div>
          </div>
        </div>

        <footer class="gk-footer">
          <div class="gk-container gk-footer-main">
            <div class="gk-footer-brand">
              <a routerLink="/" class="gk-logo">
                <svg class="gk-logo-img gk-footer-mark" viewBox="0 0 48 48" fill="none" stroke="#e49724" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M9 27H39C38 36 32 40 24 40S10 36 9 27ZM9 27H39M20 21C10 13 23 13 19 5M28 21C19 12 33 13 29 5M13 43H35"/>
                </svg>
                <span class="gk-logo-text">
                  <strong>{{ brandShort() }}</strong>
                  <small>— KITCHEN —</small>
                </span>
              </a>
              <p>Where every craving finds a flavor. Thank you for being a part of our journey.</p>
            </div>

            <div class="gk-footer-links">
              <h5>Quick Links</h5>
              <div class="gk-two-link-cols">
                <div>
                  <a href="#home">Home</a>
                  <a href="#menu">Menu</a>
                  <a routerLink="/login">Customer</a>
                  <a routerLink="/portal/login">Staff</a>
                </div>
                <div>
                  <a href="#services">Services</a>
                  <a href="#about">About Us</a>
                  <a href="#contact">Contact Us</a>
                </div>
              </div>
            </div>

            <div class="gk-footer-links">
              <h5>Popular Dishes</h5>
              <a href="#menu" *ngFor="let dish of popularDishes()" (click)="openPopularDish(dish.name)">&gt; {{ dish.name }}</a>
              <p *ngIf="!popularDishes().length">Explore our current menu.</p>
            </div>

            <div class="gk-footer-news">
              <h5>Stay Connected</h5>
              <p>Contact us for restaurant enquiries and updates.</p>
              <a class="gk-btn-amber" href="#contact">CONTACT US →</a>
            </div>

            <div class="gk-footer-seal">
              <div class="gk-seal-box">
                <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#d98a1c" stroke-width="1.8">
                  <path d="M4 18h16M6 18a6 6 0 0 1 12 0M12 9v2" />
                </svg>
                <div>
                  <strong>Great Food. Great Time.</strong>
                  <span>Every Time.</span>
                </div>
              </div>
            </div>
          </div>

          <div class="gk-footer-bottom">
            <div class="gk-container gk-footer-bottom-inner">
              <span>© {{ currentYear }} {{ fullBrandName() }}. All Rights Reserved.
                <strong class="gk-footer-feature-count" title="Features in project scope"> · 305 Features</strong>
              </span>
              <div>
                <button type="button" class="gk-footer-legal" (click)="openLegal('privacy-policy', legalDialog)">Privacy Policy</button>
                <span>|</span>
                <button type="button" class="gk-footer-legal" (click)="openLegal('terms-and-conditions', legalDialog)">Terms &amp; Conditions</button>
                <span>|</span>
                <a href="#home">Back to Top ↑</a>
              </div>
            </div>
          </div>
        </footer>
        <dialog #legalDialog class="gk-public-dialog gk-legal-dialog" aria-labelledby="gk-legal-title" (click)="closeOnBackdrop($event, legalDialog)">
          <div class="gk-dialog-header"><h3 id="gk-legal-title">{{ legalTitle() }}</h3><button type="button" class="gk-dialog-close" (click)="legalDialog.close()" aria-label="Close document">×</button></div>
          <p *ngIf="legalLoading()">Loading document…</p>
          <p *ngIf="!legalLoading()" class="gk-legal-content">{{ legalContent() }}</p>
        </dialog>
      </section>
    </div>
  `,
  styles: [`
    :host {
      --bg-cream: #fbf4e4;
      --bg-cream-warm: #f5ebd5;
      --ink-forest: #182313;
      --gold: #d98a1c;
      --gold-bright: #e49724;
      --text-dark: #1d2618;
      --text-muted: #5f6659;
      --border-sand: #e5d7b8;
      display: block;
      font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
      color: var(--text-dark);
      background: var(--bg-cream);
    }

    .gk-four-screens {
      width: 100%;
      position: relative;
      overflow-x: clip;
    }

    .gk-screen {
      min-height: 100vh;
      width: 100%;
      position: relative;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      box-sizing: border-box;
    }

    .gk-container {
      max-width: 1220px;
      width: 100%;
      margin: 0 auto;
      padding: 0 28px;
      box-sizing: border-box;
      position: relative;
      z-index: 2;
    }

    .gk-center {
      text-align: center;
    }

    .gk-screen-1-showcase {
      position: relative;
      width: 100%;
      height: 100vh;
      min-height: 620px;
      background: #141a10;
      overflow: hidden;
      line-height: 0;
    }

    .gk-hero-full-img {
      width: 100%;
      height: 100%;
      object-fit: fill;
      display: block;
    }

    .gk-top-code-bar {
      position: absolute;
      top: 6.5vh;
      left: 0;
      width: 100%;
      height: 9vh;
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0 7%;
      box-sizing: border-box;
      z-index: 1000;
      line-height: normal;
    }

    .gk-code-logo-btn {
      width: 18%;
      height: 100%;
      border-radius: 6px;
    }

    .gk-code-nav-btns {
      width: auto;
      max-width: 58%;
      height: auto;
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;
    }

    .gk-nav-pill {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 5px 10px;
      border-radius: 999px;
      background: rgba(18, 24, 14, 0.78);
      border: 1px solid rgba(217, 138, 28, 0.45);
      color: #fff8ea;
      font-size: 0.68rem;
      font-weight: 700;
      letter-spacing: 0.06em;
      text-decoration: none;
      cursor: pointer;
      transition: background 0.15s ease, color 0.15s ease, border-color 0.15s ease;
    }

    .gk-nav-pill:hover,
    .gk-nav-pill.active,
    .gk-nav-pill:focus-visible {
      background: var(--gold);
      border-color: var(--gold-bright);
      color: #ffffff;
    }

    .gk-code-tool-btns {
      width: auto;
      height: auto;
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .gk-code-icon-btn {
      position: relative;
      width: 32px;
      height: 32px;
      border-radius: 50%;
      background: rgba(18, 24, 14, 0.82);
      border: 1px solid rgba(217, 138, 28, 0.5);
      color: #fff8ea;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      text-decoration: none;
      transition: background 0.15s ease, color 0.15s ease;
    }

    .gk-code-icon-btn:hover,
    .gk-code-icon-btn:focus-visible {
      background: var(--gold);
      color: #ffffff;
    }

    .gk-cart-badge {
      position: absolute;
      top: -4px;
      right: -7px;
      background: var(--gold);
      color: #ffffff;
      font-size: 0.65rem;
      font-weight: 700;
      min-width: 15px;
      height: 15px;
      border-radius: 999px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }

    /* Compact inline search: stays between Staff and the search icon. */
    .gk-top-code-bar {
      gap: 10px;
    }

    .gk-code-logo-btn {
      flex-shrink: 0;
    }

    .gk-code-nav-btns {
      min-width: 0;
    }

    .gk-nav-pill {
      white-space: nowrap;
    }

    .gk-code-tool-btns {
      justify-content: flex-end;
      flex-shrink: 0;
    }

    .gk-code-icon-btn {
      flex-shrink: 0;
    }

    .gk-inline-search {
      display: flex;
      align-items: center;
      width: clamp(120px, 14vw, 240px);
      min-width: 0;
      animation: gkSearchExpand 0.25s ease;
    }

    .gk-inline-search input {
      width: 100%;
      min-width: 0;
      height: 34px;
      padding: 0 12px;
      box-sizing: border-box;
      background: rgba(24, 35, 19, 0.96);
      color: #fff8ea;
      border: 1px solid rgba(217, 138, 28, 0.7);
      border-radius: 999px;
      outline: none;
      font-size: 12px;
      font-family: inherit;
      transition: border-color 0.2s ease, box-shadow 0.2s ease;
    }

    .gk-inline-search input::placeholder {
      color: #d4c8ad;
    }

    .gk-inline-search input:focus {
      border-color: #e49724;
      box-shadow: 0 0 0 2px rgba(217, 138, 28, 0.2);
    }

    .gk-code-icon-btn.search-active {
      background: #d98a1c;
      border-color: #e49724;
      color: #fff;
    }

    .gk-inline-search input::-webkit-search-cancel-button {
      -webkit-appearance: none;
    }

    @keyframes gkSearchExpand {
      from { opacity: 0; transform: translateX(8px); }
      to { opacity: 1; transform: translateX(0); }
    }

    @media (max-width: 1080px) {
      .gk-inline-search {
        width: 130px;
      }

      .gk-inline-search input {
        font-size: 11px;
        padding: 0 9px;
      }
    }

    @media (max-width: 640px) {
      .gk-top-code-bar {
        gap: 4px;
        padding: 0 3%;
      }

      .gk-code-tool-btns {
        gap: 4px;
        flex-shrink: 1;
        min-width: 0;
      }

      .gk-inline-search {
        width: 100px;
      }
    }

    @media (prefers-reduced-motion: reduce) {
      .gk-inline-search {
        animation: none;
      }
    }

    .gk-hero-cta-zone {
      position: absolute;
      left: 8%;
      top: 64.5%;
      display: flex;
      gap: 14px;
      flex-wrap: wrap;
      z-index: 5;
      line-height: normal;
    }

    .gk-logo {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      text-decoration: none;
    }

    .gk-logo-img {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      object-fit: cover;
      border: 1.5px solid var(--gold);
    }

    .gk-logo-text {
      display: flex;
      flex-direction: column;
      line-height: 1.05;
    }

    .gk-logo-text strong {
      font-family: Georgia, 'Times New Roman', serif;
      font-size: 1.45rem;
      font-weight: 700;
      color: #ffffff;
    }

    .gk-logo-text small {
      font-size: 0.62rem;
      letter-spacing: 0.24em;
      color: var(--gold);
      margin-top: 2px;
    }

    .gk-btn-amber {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: var(--gold);
      color: #ffffff;
      border: none;
      border-radius: 6px;
      padding: 10px 20px;
      font-size: 0.76rem;
      font-weight: 700;
      letter-spacing: 0.06em;
      text-decoration: none;
      cursor: pointer;
    }

    .gk-btn-amber:hover {
      background: var(--gold-bright);
    }

    .gk-btn-glass {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: rgba(20, 28, 15, 0.82);
      color: #ffffff;
      border: 1px solid rgba(255, 255, 255, 0.45);
      border-radius: 6px;
      padding: 9px 20px;
      font-size: 0.76rem;
      font-weight: 700;
      letter-spacing: 0.06em;
      text-decoration: none;
    }

    .gk-screen-2 {
      background: var(--bg-cream);
      padding: 26px 0;
      justify-content: center;
    }

    .gk-wm-leaves-tl {
      position: absolute;
      top: 12px;
      left: 0;
      width: 170px;
      height: 170px;
      pointer-events: none;
      opacity: 0.65;
    }

    .gk-wm-bridge-tr {
      position: absolute;
      top: 18px;
      right: 0;
      width: 290px;
      height: 130px;
      pointer-events: none;
      opacity: 0.55;
    }

    .gk-s2-inner {
      position: relative;
      z-index: 2;
    }

    .gk-title-flourish {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 12px;
    }

    .gk-title-flourish h2,
    .gk-title-flourish h3 {
      font-family: Georgia, 'Times New Roman', serif;
      font-size: clamp(1.9rem, 3.2vw, 2.55rem);
      font-weight: 700;
      color: var(--ink-forest);
      margin: 0;
    }

    .gk-title-flourish h3 {
      font-size: clamp(1.4rem, 2.2vw, 1.8rem);
    }

    .gk-title-flourish h2 span {
      color: var(--gold);
      font-style: italic;
      font-weight: 400;
    }

    .gk-wing {
      width: 66px;
      height: 1px;
      background: linear-gradient(90deg, transparent, var(--gold));
    }

    .gk-wing:last-child {
      background: linear-gradient(270deg, transparent, var(--gold));
    }

    .gk-diamond {
      color: var(--gold);
      font-size: 0.72rem;
    }

    .gk-subtext {
      color: var(--text-muted);
      font-size: 0.88rem;
      margin: 4px 0 18px;
    }

    .gk-cat-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 14px;
    }

    .gk-cat-card {
      padding: 0;
      border: 2px solid transparent;
      border-radius: 10px;
      overflow: hidden;
      background: var(--ink-forest);
      cursor: pointer;
      text-align: left;
      box-shadow: 0 5px 14px rgba(24, 35, 19, 0.08);
    }

    .gk-cat-card.selected {
      border-color: var(--gold);
    }

    .gk-cat-img-wrap {
      height: 108px;
      overflow: hidden;
    }

    .gk-cat-img-wrap img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }

    .gk-cat-bar {
      background: var(--ink-forest);
      padding: 8px 12px;
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .gk-cat-badge {
      width: 30px;
      height: 30px;
      border-radius: 7px;
      background: rgba(217, 138, 28, 0.14);
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
    }

    .gk-cat-meta strong {
      display: block;
      color: #ffffff;
      font-size: 0.9rem;
    }

    .gk-cat-meta span {
      display: block;
      color: var(--gold);
      font-size: 0.7rem;
    }

    .gk-view-menu-row {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 12px;
      margin: 18px 0 22px;
    }

    .gk-wing-short {
      width: 56px;
      height: 1px;
      background: rgba(217, 138, 28, 0.55);
    }

    .gk-diamond-sm {
      color: var(--gold);
      font-size: 0.65rem;
    }

    .gk-view-menu-btn {
      padding: 9px 22px;
    }

    .gk-chef-box {
      position: relative;
      background: var(--ink-forest);
      border: 1px solid rgba(217, 138, 28, 0.45);
      border-radius: 10px;
      padding: 22px 34px 16px;
      box-shadow: 0 8px 22px rgba(24, 35, 19, 0.14);
    }

    .gk-chef-pill-wrap {
      position: absolute;
      top: -14px;
      left: 50%;
      transform: translateX(-50%);
    }

    .gk-chef-pill {
      background: var(--ink-forest);
      border: 1px solid rgba(217, 138, 28, 0.6);
      color: var(--gold);
      font-weight: 700;
      font-size: 0.82rem;
      padding: 4px 14px;
      border-radius: 999px;
      display: inline-flex;
      align-items: center;
      gap: 6px;
      white-space: nowrap;
    }

    .gk-round-arrow {
      position: absolute;
      top: 50%;
      transform: translateY(-50%);
      width: 28px;
      height: 28px;
      border-radius: 50%;
      border: 1px solid rgba(217, 138, 28, 0.55);
      background: var(--ink-forest);
      color: var(--gold);
      font-size: 1.1rem;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      z-index: 3;
    }

    .gk-round-arrow.left {
      left: -13px;
    }

    .gk-round-arrow.right {
      right: -13px;
    }

    .gk-chef-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 12px;
    }

    .gk-chef-card {
      background: rgba(255, 255, 255, 0.04);
      border: 1px solid rgba(255, 255, 255, 0.09);
      border-radius: 8px;
      padding: 10px;
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .gk-chef-card img {
      width: 52px;
      height: 52px;
      border-radius: 50%;
      object-fit: cover;
      flex-shrink: 0;
      border: 1.5px solid rgba(217, 138, 28, 0.65);
    }

    .gk-chef-info strong {
      display: block;
      color: #ffffff;
      font-size: 0.86rem;
    }

    .gk-chef-info p {
      margin: 2px 0 3px;
      color: #c7cfc0;
      font-size: 0.7rem;
      line-height: 1.3;
    }

    .gk-chef-price {
      color: var(--gold);
      font-weight: 700;
      font-size: 0.86rem;
    }

    .gk-menu-toolbar {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: end;
      margin: 4px 0 16px;
    }

    .gk-menu-toolbar input, .gk-menu-toolbar select {
      height: 36px;
      padding: 0 10px;
      border: 1px solid rgba(217, 138, 28, .55);
      border-radius: 7px;
      background: #fbf4e4;
      color: #182313;
      box-sizing: border-box;
      font: inherit;
      font-size: .8rem;
    }

    .gk-menu-toolbar input { flex: 1 1 160px; min-width: 0; }
    .gk-menu-filter { display: flex; flex-direction: column; gap: 4px; }
    .gk-menu-filter-label { color: #e8dabc; font-size: .7rem; }
    .gk-menu-secondary {
      border: 1px solid rgba(217, 138, 28, .65);
      border-radius: 7px;
      background: transparent;
      color: #ffce84;
      font: inherit;
      font-weight: 700;
      font-size: .75rem;
      padding: 9px 12px;
      cursor: pointer;
    }
    .gk-menu-secondary:hover, .gk-menu-secondary:focus-visible {
      background: rgba(217, 138, 28, .2);
    }
    .gk-menu-status {
      color: #fff8ea;
      text-align: center;
      font-size: .9rem;
      padding: 18px 4px;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-wrap: wrap;
      gap: 12px;
    }
    .gk-menu-page-info {
      color: #e8dabc;
      text-align: center;
      font-size: .72rem;
      margin-top: 12px;
    }
    .gk-chef-box .gk-round-arrow:disabled { opacity: .45; cursor: default; }
    .gk-menu-image-placeholder {
      width: 52px; height: 52px; flex-shrink: 0;
      border-radius: 50%; border: 1.5px solid rgba(217, 138, 28, .65);
      display: grid; place-items: center; color: #f6c476;
      background: rgba(255,255,255,.06);
    }
    .gk-menu-dish-heading { display: flex; align-items: flex-start; gap: 5px; }
    .gk-food-dot {
      width: 12px; height: 12px; flex-shrink: 0; margin-top: 2px;
      border: 1px solid #7ad77a; border-radius: 2px; display: grid; place-items: center;
    }
    .gk-food-dot::after { content: ''; width: 6px; height: 6px; border-radius: 50%; background: #7ad77a; }
    .gk-food-dot.nonveg { border-color: #ff8580; }
    .gk-food-dot.nonveg::after { background: #ff8580; }
    .gk-chef-info { min-width: 0; overflow-wrap: anywhere; }

    .gk-screen-3 {
      background: var(--bg-cream);
    }

    .gk-s3-top {
      background: var(--bg-cream-warm);
      border-top: 1px solid var(--border-sand);
      border-bottom: 1px solid var(--border-sand);
      padding: 28px 0;
      flex: 1;
      display: flex;
      align-items: center;
    }

    .gk-about-grid {
      display: grid;
      grid-template-columns: 1.05fr 1fr;
      gap: 32px;
      align-items: center;
    }

    .gk-kicker-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;
    }

    .gk-kicker-row.gk-center {
      justify-content: center;
    }

    .gk-wing-sm {
      width: 34px;
      height: 1px;
      background: rgba(217, 138, 28, 0.6);
    }

    .gk-kicker {
      font-size: 0.7rem;
      font-weight: 700;
      letter-spacing: 0.16em;
      color: var(--gold);
    }

    .gk-about-title {
      font-family: Georgia, 'Times New Roman', serif;
      font-size: clamp(2rem, 3.3vw, 2.65rem);
      color: var(--ink-forest);
      margin: 0 0 8px;
      line-height: 1.1;
    }

    .gk-about-title span {
      color: var(--gold);
      font-style: italic;
      font-weight: 400;
    }

    .gk-diamond-divider {
      display: flex;
      align-items: center;
      gap: 10px;
      margin-bottom: 12px;
      max-width: 230px;
    }

    .gk-diamond-divider span {
      flex: 1;
      height: 1px;
      background: rgba(217, 138, 28, 0.5);
    }

    .gk-diamond-divider i {
      color: var(--gold);
      font-style: normal;
      font-size: 0.72rem;
    }

    .gk-about-copy {
      color: #464e41;
      line-height: 1.55;
      font-size: 0.9rem;
      margin: 0 0 16px;
    }

    .gk-four-pillars {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 10px;
      margin-bottom: 18px;
    }

    .gk-mini-pillar {
      text-align: center;
    }

    .gk-circle-badge {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: var(--ink-forest);
      border: 1.5px solid rgba(217, 138, 28, 0.55);
      display: inline-flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 6px;
    }

    .gk-mini-pillar strong {
      display: block;
      font-size: 0.8rem;
      color: var(--ink-forest);
    }

    .gk-mini-pillar p {
      margin: 2px 0 0;
      font-size: 0.67rem;
      color: var(--text-muted);
      line-height: 1.3;
    }

    .gk-btn-dark {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: var(--ink-forest);
      color: #ffffff;
      text-decoration: none;
      padding: 10px 20px;
      border-radius: 6px;
      font-size: 0.75rem;
      font-weight: 700;
      letter-spacing: 0.08em;
    }

    .gk-about-frame {
      border-radius: 12px;
      overflow: hidden;
      border: 4px solid #ffffff;
      box-shadow: 0 12px 26px rgba(24, 35, 19, 0.14);
    }

    .gk-about-frame img {
      width: 100%;
      height: 300px;
      object-fit: cover;
      display: block;
    }

    .gk-s3-gallery {
      background: var(--bg-cream);
      padding: 24px 0 28px;
    }

    .gk-gallery-heading {
      margin-bottom: 16px;
    }

    .gk-gallery-carousel {
      position: relative;
    }

    .gk-gallery-grid {
      display: grid;
      grid-template-columns: repeat(6, 1fr);
      gap: 12px;
    }

    .gk-gallery-card {
      border-radius: 8px;
      overflow: hidden;
      background: var(--ink-forest);
      box-shadow: 0 5px 14px rgba(24, 35, 19, 0.1);
    }

    .gk-gallery-card img {
      width: 100%;
      height: 100px;
      object-fit: cover;
      display: block;
    }

    .gk-gallery-caption {
      background: var(--ink-forest);
      padding: 6px 8px;
      text-align: center;
    }

    .gk-gallery-caption span {
      color: var(--gold);
      font-size: 0.7rem;
      font-weight: 600;
    }

    .gk-screen-4 {
      background: var(--bg-cream);
    }

    .gk-s4-main {
      padding: 22px 0 18px;
      flex: 1;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
    }

    .gk-ts-grid {
      display: grid;
      grid-template-columns: 1.06fr 1fr;
      gap: 26px;
      align-items: start;
    }

    .gk-section-h2 {
      font-family: Georgia, 'Times New Roman', serif;
      font-size: clamp(1.75rem, 2.8vw, 2.2rem);
      color: var(--ink-forest);
      margin: 0 0 2px;
    }

    .gk-section-h2 span {
      color: var(--gold);
      font-style: italic;
      font-weight: 400;
    }

    .gk-subtext-sm {
      color: var(--text-muted);
      font-size: 0.78rem;
      margin: 0 0 12px;
    }

    .gk-reviews-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 12px;
    }

    .gk-review-card {
      background: #fffdf8;
      border: 1px solid var(--border-sand);
      border-radius: 10px;
      padding: 12px;
      box-shadow: 0 4px 12px rgba(24, 35, 19, 0.05);
      display: flex;
      flex-direction: column;
      justify-content: space-between;
    }

    .gk-quote-mark {
      color: var(--gold);
      font-family: Georgia, serif;
      font-size: 1.4rem;
      line-height: 0.8;
      margin-bottom: 4px;
    }

    .gk-review-text {
      font-size: 0.74rem;
      line-height: 1.42;
      color: #3a4236;
      margin: 0 0 8px;
    }

    .gk-stars {
      color: var(--gold);
      font-size: 0.76rem;
      margin-bottom: 8px;
    }

    .gk-reviewer-row {
      display: flex;
      align-items: center;
      gap: 8px;
      border-top: 1px solid #f0e6d2;
      padding-top: 8px;
    }

    .gk-avatar {
      width: 28px;
      height: 28px;
      border-radius: 50%;
      object-fit: cover;
    }

    .gk-reviewer-row strong {
      display: block;
      font-size: 0.75rem;
      color: var(--ink-forest);
    }

    .gk-reviewer-row span {
      display: block;
      font-size: 0.65rem;
      color: var(--text-muted);
    }

    .gk-occasions-grid {
      display: grid;
      grid-template-columns: repeat(5, 1fr);
      gap: 9px;
      margin-top: 12px;
    }

    .gk-occasion-card {
      background: #fffdf8;
      border: 1px solid var(--border-sand);
      border-radius: 10px;
      overflow: hidden;
      text-align: center;
      box-shadow: 0 4px 12px rgba(24, 35, 19, 0.05);
    }

    .gk-occasion-img img {
      width: 100%;
      height: 66px;
      object-fit: cover;
      display: block;
    }

    .gk-occasion-body {
      padding: 6px 5px 10px;
    }

    .gk-occasion-badge {
      width: 26px;
      height: 26px;
      border-radius: 50%;
      background: var(--ink-forest);
      border: 1px solid rgba(217, 138, 28, 0.5);
      display: inline-flex;
      align-items: center;
      justify-content: center;
      margin: -19px auto 4px;
      position: relative;
      z-index: 2;
    }

    .gk-occasion-body strong {
      display: block;
      font-size: 0.72rem;
      color: var(--ink-forest);
      line-height: 1.2;
    }

    .gk-occasion-body p {
      margin: 3px 0 0;
      font-size: 0.62rem;
      color: var(--text-muted);
      line-height: 1.28;
    }

    .gk-map-contact-row {
      margin-top: 18px;
      padding-top: 16px;
      border-top: 1px solid var(--border-sand);
      display: grid;
      grid-template-columns: 1.45fr repeat(4, 1fr);
      gap: 14px;
      align-items: start;
    }

    .gk-map-card {
      position: relative;
      border-radius: 10px;
      overflow: hidden;
      border: 1px solid var(--border-sand);
      height: 128px;
      background: #dfeef5;
    }

    .gk-map-card iframe {
      width: 100%;
      height: 128px;
      border: 0;
      display: block;
    }

    .gk-map-art {
      position: relative;
      height: 128px;
      background: linear-gradient(135deg, #eef4e6 0%, #e4edd8 55%, #f5efe0 100%);
    }

    .gk-river-band {
      position: absolute;
      top: 12px;
      left: -10px;
      width: 72%;
      height: 78px;
      background: #9ac6db;
      transform: rotate(-18deg);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #26566e;
      font-size: 0.68rem;
      font-weight: 600;
    }

    .gk-bridge-line {
      position: absolute;
      top: 44px;
      left: 16%;
      background: #fff;
      padding: 2px 5px;
      border-radius: 4px;
      font-size: 0.6rem;
      color: #333;
    }

    .gk-pin-marker {
      position: absolute;
      top: 52px;
      left: 52%;
      background: #c62828;
      color: #fff;
      font-size: 0.64rem;
      font-weight: 700;
      padding: 2px 8px;
      border-radius: 999px;
    }

    .gk-place-tag {
      position: absolute;
      font-size: 0.62rem;
      color: #374151;
      font-weight: 600;
    }

    .gk-place-tag.t1 {
      top: 10px;
      left: 46%;
    }

    .gk-place-tag.t2 {
      top: 26px;
      right: 12px;
    }

    .gk-directions-btn {
      position: absolute;
      left: 8px;
      bottom: 8px;
      background: var(--ink-forest);
      color: #ffffff;
      text-decoration: none;
      font-size: 0.64rem;
      font-weight: 700;
      padding: 5px 9px;
      border-radius: 5px;
      z-index: 2;
    }

    .gk-info-col {
      text-align: center;
    }

    .gk-circle-badge-sm {
      width: 34px;
      height: 34px;
      border-radius: 50%;
      background: var(--ink-forest);
      border: 1.5px solid rgba(217, 138, 28, 0.55);
      display: inline-flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 4px;
    }

    .gk-info-col h4 {
      margin: 2px 0 4px;
      font-size: 0.84rem;
      color: var(--ink-forest);
    }

    .gk-info-col p {
      margin: 1px 0;
      font-size: 0.68rem;
      color: #464e41;
      line-height: 1.35;
    }

    .gk-amber-note {
      display: inline-block;
      margin-top: 3px;
      font-size: 0.66rem;
      font-weight: 700;
      color: var(--gold);
    }

    .gk-socials {
      display: flex;
      justify-content: center;
      gap: 7px;
      margin: 4px 0;
    }

    .gk-socials a {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: var(--ink-forest);
      color: #ffffff;
      text-decoration: none;
      font-size: 0.72rem;
      font-weight: 700;
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }

    .gk-footer {
      background: var(--ink-forest);
      color: #e6dfd0;
      padding-top: 22px;
    }

    .gk-footer-main {
      display: grid;
      grid-template-columns: 1.25fr 1.15fr 1fr 1.25fr 1.1fr;
      gap: 20px;
      padding-bottom: 18px;
      align-items: start;
    }

    .gk-footer-brand p {
      font-size: 0.72rem;
      color: #c4bdb0;
      line-height: 1.45;
      margin: 8px 0 0;
      max-width: 230px;
    }

    .gk-footer h5 {
      margin: 0 0 8px;
      color: #ffffff;
      font-size: 0.84rem;
      font-weight: 700;
    }

    .gk-footer-links a {
      color: #c4bdb0;
      text-decoration: none;
      font-size: 0.72rem;
      display: block;
      margin-bottom: 3px;
    }

    .gk-footer-links a:hover {
      color: var(--gold);
    }

    .gk-two-link-cols {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 8px;
    }

    .gk-footer-news p {
      font-size: 0.7rem;
      color: #c4bdb0;
      margin: 0 0 8px;
    }

    .gk-news-form {
      display: flex;
      background: #ffffff;
      border-radius: 5px;
      overflow: hidden;
    }

    .gk-news-form input {
      flex: 1;
      border: none;
      padding: 7px 9px;
      font-size: 0.72rem;
      color: #1d2618;
      outline: none;
    }

    .gk-news-form button {
      background: var(--gold);
      color: #ffffff;
      border: none;
      padding: 0 11px;
      font-weight: 700;
      cursor: pointer;
    }

    .gk-news-ok {
      display: block;
      margin-top: 4px;
      color: var(--gold);
      font-size: 0.68rem;
    }

    .gk-seal-box {
      border: 1px solid rgba(217, 138, 28, 0.45);
      border-radius: 8px;
      padding: 11px 12px;
      background: rgba(255, 255, 255, 0.03);
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .gk-seal-box strong {
      display: block;
      color: var(--gold);
      font-size: 0.78rem;
    }

    .gk-seal-box span {
      font-size: 0.72rem;
      color: #e6dfd0;
    }

    .gk-footer-bottom {
      border-top: 1px solid rgba(255, 255, 255, 0.1);
      padding: 10px 0;
      font-size: 0.68rem;
      color: #a9a295;
    }

    .gk-footer-bottom-inner {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 10px;
    }

    .gk-footer-bottom a {
      color: #a9a295;
      text-decoration: none;
      margin: 0 6px;
    }

    .gk-btn-dark { border: 0; cursor: pointer; font-family: inherit; }
    .gk-menu-order-link { display: flex; justify-content: center; margin-top: 12px; }
    .gk-about-details { margin-top: 16px; padding: 14px; background: rgba(255,255,255,.45); border: 1px solid var(--border-sand); border-radius: 8px; }
    .gk-about-details h3 { margin: 0 0 8px; font-size: 1rem; }
    .gk-about-details p { font-size: .85rem; line-height: 1.5; margin: 0 0 8px; }
    .gk-text-link { display: inline-block; margin-right: 15px; color: #68511c; font-weight: 700; font-size: .8rem; }
    .gk-photo-note { margin: 6px 0 14px; font-size: .73rem; color: var(--text-muted); }
    .gk-gallery-card { border: 0; padding: 0; cursor: pointer; font: inherit; width: 100%; }
    .gk-gallery-card:hover, .gk-gallery-card:focus-visible { outline: 2px solid var(--gold); outline-offset: 3px; }
    .gk-public-dialog { width: min(760px, 92vw); max-height: 88vh; overflow: auto; border: 1px solid var(--gold); border-radius: 12px; background: var(--ink-forest); color: #fff8ea; box-sizing: border-box; padding: 18px; line-height: 1.5; }
    .gk-public-dialog::backdrop { background: rgba(0,0,0,.76); }
    .gk-dialog-header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
    .gk-dialog-header h3 { margin: 0; color: #f6c476; font-size: 1.25rem; }
    .gk-dialog-close { border: 1px solid var(--gold); border-radius: 50%; color: #fff8ea; background: transparent; width: 34px; height: 34px; font-size: 1.4rem; cursor: pointer; flex-shrink: 0; }
    .gk-gallery-enlarged { display: block; width: 100%; max-height: 60vh; object-fit: contain; background: #10180e; border-radius: 7px; }
    .gk-dialog-nav { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-top: 14px; }
    .gk-review-initials { display: grid; place-items: center; background: var(--ink-forest); color: #ffce84; border-radius: 50%; width: 32px; height: 32px; font-size: .75rem; font-weight: 700; flex-shrink: 0; }
    .gk-review-status { padding: 18px; border: 1px solid var(--border-sand); border-radius: 8px; text-align: center; background: #fffaf0; color: var(--text-muted); }
    .gk-service-link { display: inline-block; color: #765018; font-size: .7rem; font-weight: 700; margin-top: 8px; text-decoration: underline; }
    .gk-info-col a { color: inherit; overflow-wrap: anywhere; }
    .gk-map-neutral { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 10px 16px 34px; box-sizing: border-box; gap: 8px; background: #e7eadb; text-align: center; }
    .gk-map-neutral span { font-size: .75rem; }
    /* Screen 3 and 4: final layout polish, without changing the hero or menu. */
    .gk-screen-3, .gk-screen-4 { min-height: auto; }
    .gk-s3-top { padding: clamp(42px, 5vw, 66px) 0; }
    .gk-s3-gallery { padding: 35px 0 42px; }
    .gk-gallery-card {
      display: flex;
      flex-direction: column;
      text-align: center;
      transition: transform .18s ease, box-shadow .18s ease;
    }
    .gk-gallery-card:hover { transform: translateY(-3px); box-shadow: 0 9px 22px rgba(24,35,19,.17); }
    .gk-gallery-card img { height: auto; aspect-ratio: 1.55; object-fit: cover; }
    .gk-gallery-caption { flex: 1; width: 100%; box-sizing: border-box; padding: 9px 5px; }
    .gk-gallery-caption span { color: #f6c476; font-size: .72rem; }
    .gk-gallery-caption small { display: block; color: #cec8b9; font-size: .58rem; margin-top: 3px; }
    .gk-s4-main { padding: 40px 0 25px; gap: 30px; justify-content: flex-start; }
    .gk-ts-grid { align-items: start; }
    .gk-review-empty {
      display: flex; flex-direction: column; align-items: center; justify-content: center;
      min-height: 180px; padding: 22px; text-align: center; box-sizing: border-box;
      border-radius: 12px; border: 1px solid var(--border-sand); background: #fffdf8;
      box-shadow: 0 5px 15px rgba(24,35,19,.05);
    }
    .gk-empty-review-icon { color: #c48224; margin-bottom: 6px; }
    .gk-reviewer-row .gk-review-initials { display: grid; place-items: center; color: #ffce84; }
    .gk-review-empty h3 { margin: 0 0 6px; color: var(--ink-forest); font-size: 1rem; }
    .gk-review-empty p { color: var(--text-muted); font-size: .78rem; line-height: 1.5; margin: 0 0 15px; }
    .gk-review-empty .gk-btn-dark { font-size: .68rem; }
    .gk-occasion-card { display: flex; flex-direction: column; }
    .gk-occasion-body { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 5px; }
    .gk-occasion-body p { flex: 1; line-height: 1.4; }
    .gk-occasion-body .gk-service-link {
      display: block; width: 100%; box-sizing: border-box; padding: 7px 3px;
      margin-top: 5px; border-radius: 5px; background: #f5ebd5; color: #684713;
      text-decoration: none; text-align: center;
    }
    .gk-occasion-body .gk-service-link:hover, .gk-occasion-body .gk-service-link:focus-visible {
      background: var(--ink-forest); color: #fff8ea;
    }
    .gk-map-contact-row { margin-top: 0; padding-top: 20px; gap: 18px; }
    .gk-map-card { height: auto; min-width: 0; background: #fffdf8; }
    .gk-map-card iframe { height: 128px; }
    .gk-map-card .gk-map-neutral { position: relative; min-height: 100px; padding: 12px; }
    .gk-map-card .gk-directions-btn {
      position: static; display: block; border-radius: 0; padding: 8px 10px; text-align: center;
    }
    .gk-info-col .gk-hours-note { margin-top: 5px; font-size: .64rem; color: var(--text-muted); }
    .gk-info-col .gk-socials { flex-wrap: wrap; gap: 5px; }
    .gk-info-col .gk-socials a {
      width: auto; height: auto; min-height: 24px; box-sizing: border-box; padding: 4px 9px;
      gap: 5px; border-radius: 999px; background: var(--ink-forest); color: #fff8ea;
      font-size: .65rem; text-decoration: none;
    }
    .gk-social-symbol { color: #f6c476; font-size: .75rem; font-weight: 700; }
    .gk-info-col .gk-socials a:hover, .gk-info-col .gk-socials a:focus-visible { background: #3a4b31; }
    /* The final two homepage slides: fit the regular content below the persistent header.
       min-height instead of height allows long CMS text and expanded About content to grow. */
    @media (min-width: 1081px) {
      .gk-screen-3, .gk-screen-4 {
        min-height: calc(100vh - var(--gk-anchor-offset, 85px));
        min-height: calc(100dvh - var(--gk-anchor-offset, 85px));
      }

      .gk-screen-3 .gk-s3-top { padding: clamp(12px, 2vh, 24px) 0; }
      .gk-screen-3 .gk-about-grid { gap: 26px; }
      .gk-screen-3 .gk-about-frame img { height: clamp(180px, 29vh, 265px); }
      .gk-screen-3 .gk-photo-note { margin: 5px 0 5px; }
      .gk-screen-3 .gk-about-title { margin-bottom: 6px; font-size: clamp(1.9rem, 3vw, 2.5rem); }
      .gk-screen-3 .gk-diamond-divider { margin-bottom: 8px; }
      .gk-screen-3 .gk-about-copy { margin-bottom: 11px; line-height: 1.45; }
      .gk-screen-3 .gk-four-pillars { margin-bottom: 12px; }
      .gk-screen-3 .gk-circle-badge { width: 34px; height: 34px; margin-bottom: 4px; }
      .gk-screen-3 .gk-s3-gallery { padding: 15px 0 18px; }
      .gk-screen-3 .gk-gallery-heading { margin-bottom: 5px; }
      .gk-screen-3 .gk-gallery-carousel { margin-top: 10px; }
      .gk-screen-3 .gk-gallery-card img { height: clamp(86px, 13.5vh, 126px); aspect-ratio: auto; }
      .gk-screen-3 .gk-gallery-caption { padding: 6px 4px; }
      .gk-screen-3 .gk-gallery-caption small { margin-top: 2px; }

      .gk-screen-4 .gk-s4-main {
        padding: clamp(12px, 2vh, 21px) 0 13px;
        gap: clamp(10px, 2vh, 20px);
        justify-content: space-between;
      }
      .gk-screen-4 .gk-section-h2 { font-size: clamp(1.65rem, 2.6vw, 2.1rem); line-height: 1.13; }
      .gk-screen-4 .gk-subtext-sm { margin: 3px 0 9px; }
      .gk-screen-4 .gk-reviews-grid { gap: 9px; }
      .gk-screen-4 .gk-review-card { min-width: 0; padding: 10px; }
      .gk-screen-4 .gk-review-text { line-height: 1.38; margin-bottom: 6px; overflow-wrap: anywhere; }
      .gk-screen-4 .gk-stars { margin-bottom: 6px; }
      .gk-screen-4 .gk-reviewer-row { padding-top: 6px; gap: 6px; }
      .gk-screen-4 .gk-occasions-grid { margin-top: 8px; gap: 8px; }
      .gk-screen-4 .gk-occasion-img img { height: clamp(55px, 8.5vh, 75px); }
      .gk-screen-4 .gk-occasion-body { padding: 5px 5px 7px; gap: 3px; }
      .gk-screen-4 .gk-occasion-body p { line-height: 1.3; margin-top: 2px; }
      .gk-screen-4 .gk-occasion-body .gk-service-link { padding: 6px 2px; margin-top: 4px; }
      .gk-screen-4 .gk-map-contact-row { padding-top: 13px; gap: 14px; }
      .gk-screen-4 .gk-map-card iframe { height: clamp(88px, 14vh, 132px); }
      .gk-screen-4 .gk-map-card .gk-map-neutral { height: auto; min-height: 88px; }
      .gk-screen-4 .gk-map-card .gk-directions-btn { padding: 6px 8px; }
      .gk-screen-4 .gk-circle-badge-sm { width: 30px; height: 30px; margin-bottom: 3px; }
      .gk-screen-4 .gk-footer { padding-top: 13px; }
      .gk-screen-4 .gk-footer-main { gap: 15px; padding-bottom: 10px; }
      .gk-screen-4 .gk-footer h5 { margin-bottom: 5px; }
      .gk-screen-4 .gk-footer-brand p { margin-top: 5px; }
      .gk-screen-4 .gk-footer-links a { margin-bottom: 2px; }
      .gk-screen-4 .gk-footer-news p { margin-bottom: 5px; }
      .gk-screen-4 .gk-footer-news .gk-btn-amber { padding: 7px 11px; }
      .gk-screen-4 .gk-seal-box { padding: 8px 10px; }
      .gk-screen-4 .gk-footer-bottom { padding: 7px 0; }
    }

    @media (max-width: 1080px) {
      .gk-screen-3 .gk-about-frame img { height: clamp(190px, 40vw, 320px); }
    }
    @media (max-width: 640px) {
      .gk-screen-3 .gk-gallery-grid { grid-template-columns: repeat(2, minmax(0,1fr)); }
      .gk-screen-4 .gk-occasions-grid { grid-template-columns: repeat(2, minmax(0,1fr)); }
      .gk-screen-4 .gk-map-contact-row { grid-template-columns: 1fr; }
      .gk-screen-4 .gk-info-col { padding: 8px 0; }
      .gk-s4-main { gap: 22px; }
    }

    .gk-contact-name {
      font-weight: 700;
      color: var(--ink-forest);
      margin-bottom: 5px !important;
    }

    .gk-footer-feature-count {
      color: #f1b459;
      font-size: inherit;
      font-weight: 600;
      white-space: nowrap;
    }

    /* Preserve the original overlay on the hero; keep a compact, legible
       forest-green navigation bar at the top when scrolling the home page. */
    .gk-top-code-bar.gk-top-sticky {
      position: fixed;
      top: 0;
      height: auto;
      min-height: 58px;
      padding: 9px 4%;
      background: #182313;
      border-bottom: 1px solid rgba(228, 151, 36, .45);
      box-shadow: 0 3px 12px rgba(0, 0, 0, .16);
    }

    .gk-sticky-brand {
      display: none;
      align-items: center;
      gap: 8px;
      color: #fff8ea;
      font-family: Georgia, 'Times New Roman', serif;
      font-size: 1.05rem;
      font-weight: 700;
      line-height: 1.2;
    }

    .gk-sticky-brand svg {
      color: var(--gold-bright);
      width: 30px;
      height: 30px;
      flex-shrink: 0;
    }

    .gk-top-sticky .gk-code-logo-btn {
      display: inline-flex;
      align-items: center;
      height: auto;
      text-decoration: none;
      width: auto;
      max-width: 220px;
    }

    .gk-top-sticky .gk-sticky-brand { display: inline-flex; }
    .gk-top-sticky .gk-code-nav-btns { max-width: none; justify-content: center; }
    .gk-top-sticky .gk-nav-pill { padding: 7px 10px; }
    .gk-code-logo-btn:focus-visible { outline: 2px solid var(--gold-bright); outline-offset: 3px; }

    #home, #menu, #about, #services, #gallery, #contact {
      scroll-margin-top: var(--gk-anchor-offset, 85px);
    }

    @media (max-width: 1080px) {
      .gk-top-code-bar, .gk-top-code-bar.gk-top-sticky {
        position: sticky;
        top: 0;
        height: auto;
        min-height: 58px;
        padding: 9px 4%;
        gap: 9px;
        flex-wrap: wrap;
        background: #182313;
        border-bottom: 1px solid rgba(228, 151, 36, .45);
        box-shadow: 0 3px 12px rgba(0, 0, 0, .12);
      }

      .gk-top-code-bar .gk-code-logo-btn, .gk-top-sticky .gk-code-logo-btn {
        display: inline-flex;
        height: auto;
        width: auto;
        min-width: 0;
        max-width: 100%;
        flex: 1 1 120px;
        align-items: center;
        text-decoration: none;
      }

      .gk-sticky-brand { display: inline-flex; font-size: .95rem; }
      .gk-top-code-bar .gk-code-nav-btns {
        order: 3;
        width: 100%;
        max-width: 100%;
        flex: 1 0 100%;
        justify-content: center;
        gap: 5px;
      }
      .gk-top-code-bar .gk-nav-pill { font-size: .62rem; padding: 6px 9px; }
      .gk-top-code-bar .gk-code-tool-btns { margin-left: auto; flex: 0 1 auto; }
    }

    @media (max-width: 420px) {
      .gk-top-code-bar, .gk-top-code-bar.gk-top-sticky { padding: 7px 3%; gap: 6px; }
      .gk-sticky-brand { font-size: .82rem; }
      .gk-sticky-brand svg { width: 24px; height: 24px; }
      .gk-top-code-bar .gk-nav-pill { padding: 5px 7px; font-size: .59rem; }
      .gk-top-code-bar .gk-code-tool-btns { gap: 4px; }
      .gk-top-code-bar .gk-inline-search { width: 90px; }
    }

    .gk-footer-legal { background: none; border: none; color: #a9a295; cursor: pointer; font: inherit; padding: 0 6px; }
    .gk-footer-legal:hover, .gk-footer-legal:focus-visible { text-decoration: underline; }
    .gk-legal-content { white-space: pre-wrap; overflow-wrap: anywhere; }

    @media (max-width: 1080px) {
      .gk-screen {
        min-height: auto;
      }
      .gk-screen-1-showcase {
        height: auto;
        min-height: auto;
      }
      .gk-hero-full-img {
        height: auto;
      }
      .gk-about-grid,
      .gk-ts-grid {
        grid-template-columns: 1fr;
      }
      .gk-cat-grid,
      .gk-chef-grid {
        grid-template-columns: repeat(2, 1fr);
      }
      .gk-gallery-grid {
        grid-template-columns: repeat(3, 1fr);
      }
      .gk-occasions-grid {
        grid-template-columns: repeat(3, 1fr);
      }
      .gk-map-contact-row,
      .gk-footer-main {
        grid-template-columns: repeat(2, 1fr);
      }
    }

    @media (max-width: 640px) {
      .gk-cat-grid,
      .gk-chef-grid,
      .gk-four-pillars,
      .gk-reviews-grid,
      .gk-occasions-grid,
      .gk-gallery-grid,
      .gk-map-contact-row,
      .gk-footer-main {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class HomeComponent implements OnInit, AfterViewInit, OnDestroy {
  headerScrolled = signal(false);
  headerOffset = signal(85);
  activeSection = signal('home');
  private headerResizeObserver?: ResizeObserver;
  private headerFrame = 0;

  ngAfterViewInit(): void {
    if (typeof window !== 'undefined') {
      this.headerFrame = window.requestAnimationFrame(() => this.updateHeaderOnScroll());
      const header = document.getElementById('gk-public-header');
      if (header && typeof ResizeObserver !== 'undefined') {
        this.headerResizeObserver = new ResizeObserver(() => this.updateHeaderOnScroll());
        this.headerResizeObserver.observe(header);
      }
    }
  }

  ngOnDestroy(): void {
    this.componentDestroyed = true;
    this.headerResizeObserver?.disconnect();
    if (typeof window !== 'undefined') window.cancelAnimationFrame(this.headerFrame);
  }

  @HostListener('window:scroll')
  @HostListener('window:resize')
  @HostListener('window:hashchange')
  updateHeaderOnScroll(): void {
    if (typeof window === 'undefined') return;
    const y = window.scrollY;
    this.headerScrolled.set(y > 48);

    const header = document.getElementById('gk-public-header');
    const offset = (header?.offsetHeight || 73) + 12;
    this.headerOffset.set(offset);

    let section = 'home';
    for (const id of ['home', 'menu', 'about', 'services', 'contact']) {
      const element = document.getElementById(id);
      if (element && element.getBoundingClientRect().top <= offset + 28) {
        section = id;
      }
    }

    // Contact is near the footer and may not reach the top of the viewport.
    if (y > 48 && window.location.hash === '#contact' && y + window.innerHeight >= document.documentElement.scrollHeight - 5) {
      section = 'contact';
    }
    this.activeSection.set(section);
  }

  brandShort = signal("Godavari’s");
  fullBrandName = signal("Godavari’s Kitchen");
  tagline = signal('Where Every Craving Finds a Flavor.');
  aboutText = signal(
    'Inspired by the rich culinary heritage of the Godavari region, we bring you a perfect blend of authentic Andhra flavors and worldwide cuisines. Every dish is crafted with love, using the freshest ingredients and traditional recipes.'
  );
  // Public homepage details requested for the demo; no real phone numbers.
  contactPhone = signal('+91 98XXX XXXXX');
  secondaryPhone = signal('+91 91XXX XXXXX');
  contactEmail = signal('godavariskitchen@gmail.com');
  contactAddress = signal('Near Godavari Bridge, Rajamahendravaram, Andhra Pradesh, India');
  aboutExpanded = signal(false);
  aboutHeading = signal('');
  missionStatement = signal('');
  establishedYear = signal<number | null>(null);
  readonly defaultAboutImage = 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1100&q=85';
  aboutImage = signal(this.defaultAboutImage);
  galleryIllustrative = signal(true);
  previewImage = signal<GalleryCard | null>(null);
  reviewsLoading = signal(true);
  reviewsError = signal(false);
  reviewCount = signal(0);
  reviewAverage = signal<number | null>(null);
  socialLinks = signal<{platform: string; profileUrl: string}[]>([]);
  popularDishes = signal<PublicMenuItem[]>([]);
  currentYear = new Date().getFullYear();
  legalTitle = signal('');
  legalLoading = signal(false);
  legalContent = signal('');
  private legalRequest = 0;

  searchOpen = signal(false);
  searchQuery = signal('');
  selectedCategory = signal<string | null>(null);
  chefOffset = signal(0);
  galleryOffset = signal(0);
  safeMapUrl = signal<SafeResourceUrl | null>(null);
  directionsUrl = signal('');

  private readonly menuHttp = inject(HttpClient);
  private readonly menuApiBase = environment.apiBaseUrl.replace(/\/$/, '') + '/api/menu';
  menuItems = signal<PublicMenuItem[]>([]);
  menuLoading = signal(true);
  menuError = signal('');
  fullMenuOpen = signal(false);
  foodType = signal<'all' | 'veg' | 'nonveg'>('all');
  brokenMenuImages = signal<Set<number>>(new Set<number>());

  categories = signal<CategoryTile[]>([
    { name: 'Andhra Specials', keys: ['ANDHRA_SPECIALS'], image: 'https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=600&q=80' },
    { name: 'Biryanis', keys: ['BIRYANIS'], image: 'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=600&q=80' },
    { name: 'Starters', keys: ['VEG_STARTERS', 'NON_VEG_STARTERS'], image: 'https://images.unsplash.com/photo-1599487488170-d11ec9c172f0?auto=format&fit=crop&w=600&q=80' },
    { name: 'Pizza', keys: ['PIZZA'], image: 'https://images.unsplash.com/photo-1513104890138-7c749659a591?auto=format&fit=crop&w=600&q=80' },
    { name: 'Burgers', keys: ['BURGERS'], image: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=600&q=80' },
    { name: 'Fried Rice & Noodles', keys: ['FRIED_RICE_AND_NOODLES'], image: 'https://images.unsplash.com/photo-1603133872878-684f208fb84b?auto=format&fit=crop&w=600&q=80' },
    { name: 'Desserts', keys: ['DESSERTS', 'ICE_CREAMS'], image: 'https://images.unsplash.com/photo-1551024601-bec78aea704b?auto=format&fit=crop&w=600&q=80' },
    { name: 'Cool Drinks', keys: ['COOL_DRINKS'], image: 'https://images.unsplash.com/photo-1544145945-f90425340c7e?auto=format&fit=crop&w=600&q=80' }
  ]);

  menuPanelTitle = computed(() => {
    if (this.selectedCategory()) return this.selectedCategory();
    if (this.searchQuery().trim()) return 'Search Results';
    return this.fullMenuOpen() ? 'Full Menu' : "Chef's Recommendation";
  });

  filteredMenuItems = computed(() => {
    const query = this.searchQuery().trim().toLowerCase();
    const selected = this.categories().find(c => c.name === this.selectedCategory());
    const foodType = this.foodType();
    const browse = this.fullMenuOpen() || !!selected || !!query;
    return this.menuItems().filter(item => {
      if (!browse && item.signature !== true) return false;
      if (selected && !selected.keys.includes(item.category)) return false;
      if (foodType === 'veg' && item.vegetarian !== true) return false;
      if (foodType === 'nonveg' && item.vegetarian !== false) return false;
      const haystack = [item.name, item.description || '', this.menuCategoryLabel(item.category)].join(' ').toLowerCase();
      return !query || query.split(/\s+/).every(word => haystack.includes(word));
    });
  });

  menuPageCount = computed(() => Math.ceil(this.filteredMenuItems().length / 4));
  menuPageEnd = computed(() => Math.min((this.chefOffset() + 1) * 4, this.filteredMenuItems().length));
  visibleChefPicks = computed(() => this.filteredMenuItems().slice(this.chefOffset() * 4, this.menuPageEnd()));

  menuCategoryLabel(category: string): string {
    return category.toLowerCase().split('_').map(word => word.charAt(0).toUpperCase() + word.slice(1)).join(' ');
  }

  categoryCountLabel(category: CategoryTile): string {
    if (this.menuLoading()) return 'Loading…';
    if (this.menuError()) return 'Unavailable';
    const count = this.menuItems().filter(item => category.keys.includes(item.category)).length;
    return count + (count === 1 ? ' item' : ' items');
  }

  loadPublicMenu(): void {
    this.menuLoading.set(true);
    this.menuError.set('');
    this.chefOffset.set(0);
    this.menuHttp.get<PublicMenuResponse>(this.menuApiBase + '/explore')
      .pipe(timeout(15000))
      .subscribe({
        next: response => {
          if (!response?.success || !Array.isArray(response.data)) {
            this.menuItems.set([]);
            this.menuError.set('Unable to load the menu. Please try again.');
          } else {
            this.brokenMenuImages.set(new Set<number>());
            const origin = environment.apiBaseUrl.replace(/\/$/, '');
            this.menuItems.set(response.data.map(item => ({
              ...item,
              price: Number(item.price),
              imageUrl: item.imageUrl?.startsWith('/uploads/') ? origin + item.imageUrl : item.imageUrl
            })));
          }
          this.menuLoading.set(false);
        },
        error: () => {
          this.menuItems.set([]);
          this.menuError.set('Unable to load the menu. Please try again.');
          this.menuLoading.set(false);
        }
      });
  }

  markMenuImageBroken(id: number): void {
    this.brokenMenuImages.update(ids => new Set([...ids, id]));
  }

  updateMenuSearch(value: string, global = true): void {
    this.searchQuery.set(value);
    if (global && value.trim()) this.selectedCategory.set(null);
    this.chefOffset.set(0);
  }

  openMenuSearch(): void {
    this.fullMenuOpen.set(true);
    this.chefOffset.set(0);
    this.searchOpen.set(false);
    document.getElementById('menu')?.scrollIntoView({ behavior: 'smooth' });
  }

  showFullMenu(): void {
    this.fullMenuOpen.set(true);
    this.clearMenuFilters();
  }

  toggleFullMenu(): void {
    if (this.fullMenuOpen() && !this.selectedCategory() && !this.searchQuery().trim()) {
      this.fullMenuOpen.set(false);
      this.clearMenuFilters();
    } else {
      this.showFullMenu();
    }
  }

  setFoodType(value: 'all' | 'veg' | 'nonveg'): void {
    this.foodType.set(value);
    this.chefOffset.set(0);
  }

  clearMenuFilters(): void {
    this.selectedCategory.set(null);
    this.searchQuery.set('');
    this.foodType.set('all');
    this.chefOffset.set(0);
  }

  storyPillars = [
    { title: 'Fresh Ingredients', desc: 'We value fresh ingredients and authentic flavors.', icon: 'M3 20C3 10 10 4 21 3C20 14 14 21 3 20ZM3 21L15 9' },
    { title: 'Expert Chefs', desc: 'Inspired by culinary skill and traditional recipes.', icon: 'M7 14A4 4 0 1 1 8 6A4 4 0 0 1 16 6A4 4 0 1 1 17 14V20H7ZM7 17H17' },
    { title: 'Family Ambience', desc: 'A welcoming place for family and friends.', icon: 'M8 11A3 3 0 1 0 8 5A3 3 0 0 0 8 11ZM16 11A3 3 0 1 0 16 5A3 3 0 0 0 16 11ZM2 21V17A5 5 0 0 1 12 17V21M12 21V17A5 5 0 0 1 22 17V21' },
    { title: 'Happy Customers', desc: 'Good food and warm hospitality are our priorities.', icon: 'M12 21L3 12A5 5 0 0 1 12 6A5 5 0 0 1 21 12Z' }
  ];

  private readonly illustrativeGallery: GalleryCard[] = [
    { label: 'Restaurant Interior', image: this.defaultAboutImage, illustrative: true, caption: 'Illustrative dining inspiration' },
    { label: 'Dining Area', image: 'https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=1000&q=80', illustrative: true, caption: 'Illustrative dining inspiration' },
    { label: 'Godavari Inspiration', image: '/images/hero-godavari.png', illustrative: true, caption: 'Godavari-inspired brand artwork' },
    { label: 'Signature Dishes', image: 'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=1000&q=80', illustrative: true, caption: 'Illustrative food image' },
    { label: 'Delicious Desserts', image: 'https://images.unsplash.com/photo-1551024601-bec78aea704b?auto=format&fit=crop&w=1000&q=80', illustrative: true, caption: 'Illustrative food image' },
    { label: 'Happy Moments', image: 'https://images.unsplash.com/photo-1528605248644-14dd04022da1?auto=format&fit=crop&w=1000&q=80', illustrative: true, caption: 'Illustrative dining image' }
  ];
  galleryItems = signal<GalleryCard[]>([...this.illustrativeGallery]);

  visibleGallery = computed(() => {
    const list = this.galleryItems();
    const n = list.length;
    if (!n) return [];
    const start = ((this.galleryOffset() % n) + n) % n;
    return Array.from({ length: Math.min(6, n) }, (_, idx) => list[(start + idx) % n]);
  });

  previewPosition = computed(() => this.galleryItems().indexOf(this.previewImage()!) + 1);
  testimonials = signal<TestimonialCard[]>([]);
  private readonly sampleReviews: TestimonialCard[] = [
    { author: 'Sample Guest 1', initials: 'G1', rating: 5, quote: 'The Andhra spices and biryani would be a wonderful choice for a family lunch.' },
    { author: 'Sample Guest 2', initials: 'G2', rating: 5, quote: 'A welcoming dining atmosphere for enjoying a meal with friends and family.' },
    { author: 'Sample Guest 3', initials: 'G3', rating: 4, quote: 'A varied menu with delicious-looking starters, main courses and desserts.' }
  ];
  displayedReviews = computed(() => this.testimonials().length
    ? this.testimonials()
    : (this.reviewsLoading() ? [] : this.sampleReviews));

  occasions: OccasionCard[] = [
    {
      title: 'Birthday Celebrations',
      icon: 'M4 20H20V11H4ZM4 15C7 18 9 12 12 15S17 17 20 15M8 11V7M12 11V5M16 11V7',
      action: 'Reserve Table',
      destination: '/login',
      desc: 'Make birthdays special with great food and beautiful moments.',
      image: 'https://images.unsplash.com/photo-1558636508-e0db3814bd1d?auto=format&fit=crop&w=400&q=80'
    },
    {
      title: 'Family Gatherings',
      icon: 'M8 10A3 3 0 1 0 8 4A3 3 0 0 0 8 10ZM16 10A3 3 0 1 0 16 4A3 3 0 0 0 16 10ZM2 20V17A6 6 0 0 1 14 17V20M14 12A5 5 0 0 1 22 17V20',
      action: 'Reserve Table',
      destination: '/login',
      desc: 'A perfect place to enjoy quality time with your loved ones.',
      image: 'https://images.unsplash.com/photo-1528605248644-14dd04022da1?auto=format&fit=crop&w=400&q=80'
    },
    {
      title: 'Corporate Dining',
      icon: 'M3 7H21V20H3ZM8 7V4H16V7M3 12H21M10 12V15H14V12',
      action: 'Enquire',
      destination: '#contact',
      desc: 'Professional ambience for meetings, dinners & corporate events.',
      image: 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=400&q=80'
    },
    {
      title: 'Bulk Orders & Catering',
      icon: 'M3 18H21M5 16A7 7 0 0 1 19 16M12 7V5M2 21H22',
      action: 'Enquire',
      destination: '#contact',
      desc: 'From small gatherings to big events, we cater to all.',
      image: 'https://images.unsplash.com/photo-1555244162-803834f70033?auto=format&fit=crop&w=400&q=80'
    },
    {
      title: 'Takeaway & Delivery',
      icon: 'M3 6H15V17H3ZM15 10H19L22 14V17H15M8 20A2 2 0 1 0 8 16A2 2 0 0 0 8 20ZM18 20A2 2 0 1 0 18 16A2 2 0 0 0 18 20Z',
      action: 'View Menu',
      destination: '#menu',
      desc: 'Enjoy your favorite meals at your convenience.',
      image: 'https://images.unsplash.com/photo-1526367790999-0150786686a2?auto=format&fit=crop&w=400&q=80'
    }
  ];

  openingHours = signal<string[]>([
    'Mon – Sat: 11:00 AM – 11:00 PM',
    'Sunday: 10:00 AM – 12:00 AM (midnight)'
  ]);

  private sanitizer = inject(DomSanitizer);
  private readonly publicApiBase = environment.apiBaseUrl.replace(/\/$/, '') + '/api';

  ngOnInit(): void {
    this.configurePublicLocation();
    this.loadPublicMenu();
    this.loadRemainingHome();
  }

  private publicGet<T>(path: string, next: (value: T) => void, onError: () => void = () => {}): void {
    this.menuHttp.get<T>(this.publicApiBase + path).pipe(timeout(15000)).subscribe({ next, error: onError });
  }

  private validWebUrl(value?: string | null): string {
    if (!value) return '';
    try { const u = new URL(value); return u.protocol === 'https:' || u.protocol === 'http:' ? u.href : ''; } catch { return ''; }
  }

  private imageUrl(value?: string | null): string {
    const image = value?.trim() || '';
    if (image.startsWith('/uploads/')) return environment.apiBaseUrl.replace(/\/$/, '') + image;
    if (image.startsWith('/') && !image.startsWith('//')) return image;
    return this.validWebUrl(image);
  }

  private galleryLoadVersion = 0;
  private componentDestroyed = false;

  private async mergeGalleryImages(list: GalleryCard[]): Promise<void> {
    const version = ++this.galleryLoadVersion;
    const checked = await Promise.all(list.map(async item => (await this.imageLoads(item.image)) ? item : null));
    if (this.componentDestroyed || version !== this.galleryLoadVersion) return;
    const valid = checked.filter((item): item is GalleryCard => item !== null);
    const unique = valid.filter((item, index) => valid.findIndex(other => other.image === item.image) === index);
    const extras = this.illustrativeGallery.filter(item => !unique.some(other => other.image === item.image))
      .slice(0, Math.max(0, 6 - unique.length));
    const combined = [...unique, ...extras];
    // Keep the currently opened image valid when CMS data arrives.
    if (this.previewImage() && !combined.includes(this.previewImage()!)) {
      const existing = combined.find(item => item.image === this.previewImage()!.image);
      this.previewImage.set(existing || combined[0] || null);
    }
    this.galleryOffset.set(0);
    this.galleryItems.set(combined);
    this.galleryIllustrative.set(unique.length === 0);
  }

  private imageLoads(src: string): Promise<boolean> {
    if (typeof Image === 'undefined') return Promise.resolve(false);
    return new Promise(resolve => {
      const img = new Image();
      let finished = false;
      const finish = (ok: boolean) => {
        if (finished) return;
        finished = true;
        clearTimeout(timer);
        img.onload = null;
        img.onerror = null;
        resolve(ok);
      };
      const timer = setTimeout(() => finish(false), 6500);
      img.onload = () => finish(img.naturalWidth > 0);
      img.onerror = () => finish(false);
      img.src = src;
    });
  }

  handleAboutImageError(event: Event): void {
    if (this.aboutImage() !== this.defaultAboutImage) {
      this.aboutImage.set(this.defaultAboutImage);
    } else {
      this.useGalleryPlaceholder(event);
    }
  }

  openPopularDish(name: string): void {
    this.fullMenuOpen.set(true);
    this.clearMenuFilters();
    this.updateMenuSearch(name);
  }

  private configurePublicLocation(): void {
    // Map points to the named public landmark, not a verified restaurant address.
    const query = encodeURIComponent('Godavari Bridge, Rajamahendravaram, Andhra Pradesh, India');
    this.directionsUrl.set('https://www.google.com/maps/search/?api=1&query=' + query);
    this.safeMapUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(
      'https://maps.google.com/maps?q=' + query + '&z=14&output=embed'
    ));
  }

  private loadRemainingHome(): void {
    this.publicGet<any>('/cms/restaurant-info', r => {
      if (r?.restaurantName) { this.fullBrandName.set(r.restaurantName); this.brandShort.set(r.restaurantName.replace(/\s*Kitchen$/i, '')); }
      if (r?.tagline) this.tagline.set(r.tagline);
    });
    this.publicGet<any>('/cms/about', a => {
      if (!a) return;
      if (a.aboutStory) this.aboutText.set(a.aboutStory);
      this.aboutHeading.set(a.aboutTitle || '');
      this.missionStatement.set(a.missionStatement || '');
      this.establishedYear.set(a.establishedYear || null);
      const image = this.imageUrl(a.aboutImageUrl);
      if (image) this.aboutImage.set(image);
    });
    this.publicGet<any[]>('/cms/gallery', rows => {
      if (!Array.isArray(rows)) return;
      const list = rows.filter(r => r.active !== false && this.imageUrl(r.imageUrl)).sort((a,b) => (a.displayOrder || 0) - (b.displayOrder || 0))
        .map(r => ({label: r.title || 'Gallery image', image: this.imageUrl(r.imageUrl), caption: r.caption || ''}));
      void this.mergeGalleryImages(list);
    });
    // Contact and grouped opening hours are intentionally set above for the demo.
    // Reconnect these CMS fields after updating production contact and schedule data.
    this.publicGet<any[]>('/cms/social-media', rows => {
      if (Array.isArray(rows)) this.socialLinks.set(rows.filter(r => r.active !== false && this.validWebUrl(r.profileUrl)).map(r => ({platform: r.platform, profileUrl: this.validWebUrl(r.profileUrl)})));
    });
    this.publicGet<any>('/reviews/restaurant?size=3&sort=createdAt,desc', r => {
      if (!Array.isArray(r?.content)) { this.reviewsError.set(true); this.reviewsLoading.set(false); return; }
      this.reviewCount.set(Number(r.totalElements) || 0);
      this.testimonials.set(r.content.map((v:any) => {
        const name = String(v.customerName || 'Customer');
        return {quote: v.comments || 'Rating submitted without written feedback.', author: name, rating: Math.min(5, Math.max(0, Number(v.rating) || 0)), initials: name.trim().split(/\s+/).slice(0,2).map((n:string) => n.charAt(0).toUpperCase()).join('')};
      }));
      this.reviewsLoading.set(false);
    }, () => { this.reviewsError.set(true); this.reviewsLoading.set(false); });
    this.publicGet<number>('/reviews/restaurant/average', n => { if (typeof n === 'number' && Number.isFinite(n)) this.reviewAverage.set(n); });
    this.publicGet<PublicMenuResponse>('/menu/popular', r => { if (Array.isArray(r?.data)) this.popularDishes.set(r.data.filter(item => item.active !== false && item.available !== false && item.outOfStock !== true && !/^test(?:\s|[-_])/i.test(String(item.name || '').trim())).slice(0,4)); });
  }

  ratingStars(rating: number): string { const n = Math.min(5, Math.max(0, Math.round(rating))); return '★'.repeat(n) + '☆'.repeat(5-n); }

  socialIcon(platform: string): string {
    return ({FACEBOOK:'f', INSTAGRAM:'◎', WHATSAPP:'✆', YOUTUBE:'▶', TWITTER:'X', X_TWITTER:'X', LINKEDIN:'in', ZOMATO:'Z', SWIGGY:'S'} as Record<string,string>)[String(platform || '').toUpperCase()] || '↗';
  }

  socialLabel(platform: string): string {
    const key = String(platform || '').trim().toUpperCase();
    return ({FACEBOOK:'Facebook', INSTAGRAM:'Instagram', WHATSAPP:'WhatsApp', YOUTUBE:'YouTube', TWITTER:'X', X_TWITTER:'X', LINKEDIN:'LinkedIn', ZOMATO:'Zomato', SWIGGY:'Swiggy'} as Record<string,string>)[key] || 'Social profile';
  }

  openGallery(item: GalleryCard, dialog: HTMLDialogElement): void {
    this.previewImage.set(item);
    if (!dialog.open) {
      dialog.showModal();
      setTimeout(() => { if (dialog.open) dialog.querySelector<HTMLButtonElement>('.gk-dialog-close')?.focus(); }, 0);
    }
  }

  moveGalleryPreview(step: number): void {
    const items = this.galleryItems();
    if (!items.length || !this.previewImage()) return;
    const index = items.indexOf(this.previewImage()!);
    this.previewImage.set(items[(index + step + items.length) % items.length]);
  }

  closeOnBackdrop(event: MouseEvent, dialog: HTMLDialogElement): void { if (event.target === dialog) dialog.close(); }

  useGalleryPlaceholder(event: Event): void {
    const image = event.target as HTMLImageElement;
    if (image.src.startsWith('data:image/svg+xml,')) return;
    image.alt = 'Image unavailable';
    image.src = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="800" height="500" viewBox="0 0 800 500"><rect width="800" height="500" fill="#182313"/><text x="400" y="250" text-anchor="middle" fill="#f6c476" font-family="sans-serif" font-size="24">Image unavailable</text></svg>');
  }

  openLegal(kind: 'privacy-policy' | 'terms-and-conditions', dialog: HTMLDialogElement): void {
    const request = ++this.legalRequest;
    this.legalTitle.set(kind === 'privacy-policy' ? 'Privacy Policy' : 'Terms & Conditions');
    this.legalLoading.set(true);
    this.legalContent.set('');
    if (!dialog.open) dialog.showModal();
    this.publicGet<any>('/cms/' + kind, doc => {
      if (request !== this.legalRequest) return;
      if (doc?.title) this.legalTitle.set(doc.title);
      this.legalContent.set(doc?.active === false || !doc?.content ? 'This document is not published yet.' : doc.content);
      this.legalLoading.set(false);
    }, () => { if (request === this.legalRequest) { this.legalContent.set('Unable to load this document. Please try again later.'); this.legalLoading.set(false); } });
  }

  toggleSearch(): void {
    this.searchOpen.update((v) => !v);
  }

  toggleCategory(name: string): void {
    this.selectedCategory.update((cur) => (cur === name ? null : name));
    this.searchQuery.set('');
    this.chefOffset.set(0);
  }

  prevChef(): void {
    this.chefOffset.update(v => Math.max(0, v - 1));
  }

  nextChef(): void {
    this.chefOffset.update(v => Math.min(Math.max(0, this.menuPageCount() - 1), v + 1));
  }

  prevGallery(): void {
    this.galleryOffset.update((v) => v - 1);
  }

  nextGallery(): void {
    this.galleryOffset.update((v) => v + 1);
  }

}
