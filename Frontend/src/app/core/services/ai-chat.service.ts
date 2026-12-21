import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';

import { environment } from '../../../environments/environment';

export interface AiChatTurn {
  role: 'user' | 'assistant';
  content: string;
}

/**
 * Talks to the GK Assistant backend agent:
 * POST /api/customer/ai/chat  { message, history } -> { reply }
 * The JWT is attached automatically by authInterceptor.
 */
@Injectable({ providedIn: 'root' })
export class AiChatService {

  private readonly chatUrl = `${environment.apiBaseUrl}/api/customer/ai/chat`;

  constructor(private readonly http: HttpClient) {}

  chat(message: string, history: AiChatTurn[]): Observable<string> {
    return this.http
      .post<any>(this.chatUrl, { message, history })
      .pipe(
        map(response =>
          response?.reply ??
          response?.data?.reply ??
          'Sorry, I could not reply right now. Please try again.'
        )
      );
  }
}
