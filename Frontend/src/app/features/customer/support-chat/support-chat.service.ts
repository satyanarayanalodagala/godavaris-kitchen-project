import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { environment } from '../../../../environments/environment';

export type ChatTopic =
  'ORDER' | 'PAYMENT' | 'AVAILABILITY' | 'RESERVATION' | 'PREORDER' |
  'MENU' | 'ADVANCE' | 'CANCELLATION' | 'REFUND' | 'CONTACT';

export interface ChatQuestion {
  key: ChatTopic;
  label: string;
}

export interface ChatAsk {
  message?: string;
  questionKey?: ChatTopic;
  orderReference?: string;
  reservationId?: number;
  date?: string;
  guests?: number;
  menuSearch?: string;
  allowAi?: boolean;
}

export interface ChatReply {
  type: 'MENU' | 'ANSWER' | 'NEED_DETAILS' | 'FALLBACK' | 'FEEDBACK';
  answer: string;
  topic: ChatTopic | 'FAQ' | null;
  source: string | null;
  questions: ChatQuestion[];
  answerId: string | null;
  askFeedback: boolean;
  requiredFields: string[];
}

@Injectable({ providedIn: 'root' })
export class SupportChatService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiBaseUrl.replace(/\/$/, '') + '/api/customer/support-chat';

  questions(): Observable<ChatReply> {
    return this.http.get<ChatReply>(this.api + '/questions').pipe(timeout(30000));
  }

  ask(request: ChatAsk): Observable<ChatReply> {
    // The project's existing interceptor supplies the customer JWT.
    return this.http.post<ChatReply>(this.api + '/message', request).pipe(timeout(30000));
  }

  feedback(answerId: string, satisfied: boolean): Observable<ChatReply> {
    return this.http.post<ChatReply>(this.api + '/feedback', { answerId, satisfied }).pipe(timeout(30000));
  }
}
