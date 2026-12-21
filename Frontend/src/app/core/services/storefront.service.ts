import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, of, switchMap } from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class StorefrontService {
  private readonly baseUrl = environment.apiBaseUrl;

  constructor(private http: HttpClient) {}

  private safeGet<T>(path: string, fallback: T): Observable<T> {
    return this.http.get<any>(`${this.baseUrl}${path}`).pipe(
      switchMap((res) => of((res?.data ?? res ?? fallback) as T)),
      catchError(() => of(fallback))
    );
  }

  getRestaurantName(): Observable<string> {
    return this.safeGet<any>('/api/restaurant-name', "Godavari's Kitchen").pipe(
      switchMap((v) => of(typeof v === 'string' ? v : v?.name || "Godavari's Kitchen"))
    );
  }

  getTagline(): Observable<string> {
    return this.safeGet<any>('/api/tagline', 'Where Every Craving Finds a Flavor.').pipe(
      switchMap((v) => of(typeof v === 'string' ? v : v?.tagline || 'Where Every Craving Finds a Flavor.'))
    );
  }

  getHeroBanner(): Observable<any> {
    return this.safeGet<any>('/api/hero-banner', null);
  }

  getWhyChooseUs(): Observable<any[]> {
    return this.safeGet<any[]>('/api/why-choose-us', []);
  }

  getCategories(): Observable<any[]> {
    return this.safeGet<any[]>('/api/menu-categories', []);
  }

  getRecommendations(): Observable<any[]> {
    return this.safeGet<any[]>('/api/menu/recommendations', []);
  }

  getAbout(): Observable<any> {
    return this.safeGet<any>('/api/about-restaurant', null);
  }

  getStory(): Observable<any> {
    return this.safeGet<any>('/api/restaurant-story', null);
  }

  getGallery(): Observable<any[]> {
    return this.safeGet<any[]>('/api/gallery-preview', []);
  }

  getTestimonials(): Observable<any[]> {
    return this.safeGet<any[]>('/api/testimonials', []);
  }

  getServices(): Observable<any[]> {
    return this.safeGet<any[]>('/api/services', []);
  }

  getOpeningHours(): Observable<any[]> {
    return this.safeGet<any[]>('/api/opening-hours/active', []);
  }

  getContactInfo(): Observable<any> {
    return this.safeGet<any>('/api/contact-information', null);
  }

  getGoogleMapConfig(): Observable<any> {
    return this.safeGet<any>('/api/google-map', null);
  }
}