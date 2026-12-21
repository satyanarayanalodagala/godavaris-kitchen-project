import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component, DestroyRef, ElementRef, OnInit, OnDestroy, ViewChild, inject, signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable, finalize } from 'rxjs';
import { ChatAsk, ChatQuestion, ChatReply, ChatTopic, SupportChatService } from './support-chat.service';

interface ChatMessage {
  id: number;
  from: 'assistant' | 'customer';
  text: string;
  time: Date;
}

@Component({
  selector: 'app-support-chat',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './support-chat.component.html',
  styleUrls: ['./support-chat.component.css']
})
export class SupportChatComponent implements OnInit, OnDestroy {
  private readonly api = inject(SupportChatService);
  private readonly destroyRef = inject(DestroyRef);
  @ViewChild('conversation') private conversation?: ElementRef<HTMLElement>;

  readonly messages = signal<ChatMessage[]>([]);
  readonly questions = signal<ChatQuestion[]>([]);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly activeFeedback = signal<string | null>(null);
  readonly details = signal<ChatTopic | null>(null);
  readonly lastTopic = signal<ChatTopic | 'FAQ' | null>(null);
  readonly minDate = this.istDate();

  draft = '';
  allowAi = false;
  date = this.minDate;
  guests: number | null = 2;
  orderReference = '';
  reservationId: number | null = null;
  menuSearch = '';

  private sequence = 0;
  private retryOperation: (() => Observable<ChatReply>) | null = null;
  private scrollFrame: number | null = null;

  ngOnInit(): void {
    this.showQuestions();
  }

  ngOnDestroy(): void {
    if (this.scrollFrame !== null) cancelAnimationFrame(this.scrollFrame);
  }

  private istDate(): string {
    // 'en-CA' formatting can vary by browser, so join the date parts explicitly.
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit'
    }).formatToParts(new Date());
    const part = (type: string) => parts.find(p => p.type === type)?.value ?? '';
    return [part('year'), part('month'), part('day')].join('-');
  }

  showQuestions(): void {
    if (this.busy()) return;
    this.run(() => this.api.questions());
  }

  reset(): void {
    if (this.busy()) return;
    this.messages.set([]);
    this.questions.set([]);
    this.activeFeedback.set(null);
    this.details.set(null);
    this.lastTopic.set(null);
    this.draft = '';
    this.error.set('');
    this.resetFields();
    this.showQuestions();
  }

  choose(question: ChatQuestion): void {
    if (this.busy()) return;
    this.resetFields();
    this.ask({ questionKey: question.key }, question.label);
  }

  send(): void {
    if (this.busy()) return;
    const message = this.draft.trim();
    if (!message || message.length > 500) return;
    this.draft = '';
    if (this.activeFeedback() && /^(yes|no)[.!?]*$/i.test(message)) {
      this.feedback(/^yes/i.test(message));
      return;
    }
    this.ask({ message, allowAi: this.allowAi }, message);
  }

  feedback(satisfied: boolean): void {
    const id = this.activeFeedback();
    if (!id || this.busy()) return;
    this.append('customer', satisfied ? 'Yes, thank you.' : 'No, I still need help.');
    this.run(() => this.api.feedback(id, satisfied));
  }

  openDetails(topic: ChatTopic): void {
    if (this.busy()) return;
    this.resetFields();
    this.details.set(topic);
    this.error.set('');
  }

  cancelDetails(): void {
    if (!this.busy()) this.details.set(null);
  }

  submitDetails(): void {
    const topic = this.details();
    if (!topic || this.busy()) return;
    let request: ChatAsk = { questionKey: topic };
    let label = '';
    switch (topic) {
      case 'AVAILABILITY':
        if (!this.date || this.date < this.minDate || this.guests === null ||
            !Number.isInteger(this.guests) || this.guests < 1 || this.guests > 50) {
          this.error.set('Choose a valid date and between 1 and 50 guests.');
          return;
        }
        request = { ...request, date: this.date, guests: this.guests };
        label = 'Check tables for ' + this.guests + ' guests on ' + this.date + '.';
        break;
      case 'MENU': {
        const name = this.menuSearch.trim();
        if (!name || name.length > 100) { this.error.set('Enter a dish name or category.'); return; }
        request = { ...request, menuSearch: name };
        label = 'Check menu for ' + name + '.';
        break;
      }
      case 'ORDER':
      case 'PAYMENT': {
        const number = this.orderReference.trim();
        if (!number || number.length > 80) { this.error.set('Enter your order number from My Orders.'); return; }
        request = { ...request, orderReference: number };
        label = (topic === 'ORDER' ? 'Track order ' : 'Check payment for ') + number + '.';
        break;
      }
      case 'RESERVATION':
        if (this.reservationId === null || !Number.isSafeInteger(this.reservationId) || this.reservationId < 1) {
          this.error.set('Enter a valid numeric reservation ID.');
          return;
        }
        request = { ...request, reservationId: this.reservationId };
        label = 'Check reservation #' + this.reservationId + '.';
        break;
      default:
        return;
    }
    this.ask(request, label);
  }

  retry(): void {
    if (this.retryOperation && !this.busy()) this.run(this.retryOperation);
  }

  private ask(request: ChatAsk, display: string): void {
    this.append('customer', display);
    this.run(() => this.api.ask(request));
  }

  private run(operation: () => Observable<ChatReply>): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.retryOperation = operation;
    operation().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => { this.busy.set(false); this.scrollToBottom(); })
    ).subscribe({
      next: reply => {
        this.retryOperation = null;
        this.append('assistant', reply.answer);
        this.questions.set(reply.questions ?? []);
        this.lastTopic.set(reply.topic ?? null);
        this.activeFeedback.set(reply.askFeedback && reply.answerId ? reply.answerId : null);
        if (reply.type === 'NEED_DETAILS' && reply.topic && reply.topic !== 'FAQ') {
          this.details.set(reply.topic);
        } else {
          this.details.set(null);
        }
      },
      error: (error: unknown) => {
        const status = error instanceof HttpErrorResponse ? error.status : 0;
        const message = status === 401 || status === 403
          ? 'Your customer session is unavailable. Return to the dashboard and sign in again.'
          : status === 429 ? 'Too many requests. Wait a minute, then try again.'
          : status === 400 ? 'Please check the question or information you entered.'
          : status === 409 ? 'Feedback has already been recorded. Open the questions again.'
          : 'Support is temporarily unavailable. Try again, or use Support Requests on your dashboard.';
        this.error.set(message);
        if ([400, 401, 403, 409].includes(status)) this.retryOperation = null;
        if (status === 409) this.activeFeedback.set(null);
      }
    });
  }

  get canRetry(): boolean { return this.retryOperation !== null; }

  private resetFields(): void {
    this.date = this.istDate();
    this.guests = 2;
    this.orderReference = '';
    this.reservationId = null;
    this.menuSearch = '';
  }

  private append(from: ChatMessage['from'], text: string): void {
    // Chat history is memory-only and never cached in localStorage.
    this.messages.update(messages => [
      ...messages, { id: ++this.sequence, from, text, time: new Date() }
    ].slice(-100));
    this.scrollToBottom();
  }

  private scrollToBottom(): void {
    if (this.scrollFrame !== null) cancelAnimationFrame(this.scrollFrame);
    this.scrollFrame = requestAnimationFrame(() => {
      this.scrollFrame = null;
      const el = this.conversation?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    });
  }
}
