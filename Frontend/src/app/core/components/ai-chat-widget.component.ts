import { Component, ElementRef, OnDestroy, OnInit, ViewChild, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { filter } from 'rxjs/operators';

import { AuthService } from '../services/auth.service';
import { AiChatService, AiChatTurn } from '../services/ai-chat.service';

interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
}

/**
 * GK Assistant floating chat widget.
 * Visible only for logged-in CUSTOMER users (the backend endpoint
 * POST /api/customer/ai/chat requires the CUSTOMER role).
 *
 * How it works (the "agent loop" you will explain in interviews):
 *   widget → AiChatService (JWT attached by interceptor)
 *          → backend AiController → AiServiceImpl
 *          → live DB data (menu/orders/reservations) + OpenAI brain
 *          → reply rendered here.
 */
@Component({
  selector: 'app-ai-chat-widget',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    @if (visible()) {
      @if (open()) {
        <div class="ai-panel">
          <div class="ai-head">
            <div>
              <div class="ai-title">🍽️ GK Assistant</div>
              <div class="ai-sub">Menu · Orders · Table booking — answers instantly</div>
            </div>
            <button type="button" class="ai-close" (click)="open.set(false)" aria-label="Close chat">✕</button>
          </div>

          <div class="ai-body" #scrollMe>
            @for (m of messages(); track $index) {
              <div class="ai-bubble" [class.me]="m.role === 'user'">{{ m.text }}</div>
            }
            @if (loading()) {
              <div class="ai-bubble typing">GK Assistant is typing…</div>
            }
          </div>

          <div class="ai-chips">
            @for (chip of chips; track chip) {
              <button type="button" (click)="send(chip)">{{ chip }}</button>
            }
          </div>

          <form class="ai-input" (ngSubmit)="send(input)">
            <input
              name="aiMessage"
              [(ngModel)]="input"
              placeholder="Ask about dishes, my order, booking…"
              autocomplete="off"
              [disabled]="loading()"
            />
            <button type="submit" [disabled]="loading() || !input.trim()">Send</button>
          </form>
        </div>
      }

      <button type="button" class="ai-fab" (click)="toggle()" aria-label="Open GK Assistant">
        {{ open() ? '✕' : '💬' }}
      </button>
    }
  `,
  styles: [`
    .ai-fab {
      position: fixed; right: 20px; bottom: 20px; width: 58px; height: 58px;
      border-radius: 50%; border: 0; cursor: pointer; z-index: 999;
      background: linear-gradient(135deg, #b04a2f, #8a3324); color: #fff;
      font-size: 25px; box-shadow: 0 10px 26px rgba(90,45,20,.45);
    }
    .ai-fab:hover { filter: brightness(1.1); }
    .ai-panel {
      position: fixed; right: 20px; bottom: 90px; z-index: 999;
      width: min(360px, calc(100vw - 32px)); height: 480px; max-height: calc(100vh - 120px);
      display: flex; flex-direction: column; overflow: hidden;
      background: #fff; border: 1px solid #eadbc6; border-radius: 16px;
      box-shadow: 0 18px 44px rgba(60,30,10,.28);
      font-family: inherit;
    }
    .ai-head {
      background: linear-gradient(120deg, #7a2d1a, #a04024); color: #fff;
      padding: 13px 15px; display: flex; justify-content: space-between; align-items: flex-start;
    }
    .ai-title { font-weight: 800; font-size: 16px; font-family: Georgia, serif; }
    .ai-sub { font-size: 11.5px; opacity: .82; margin-top: 2px; }
    .ai-close { background: none; border: 0; color: #fff; font-size: 17px; cursor: pointer; }
    .ai-body { flex: 1; overflow-y: auto; padding: 12px; display: flex; flex-direction: column; gap: 8px; background: #fffaf3; }
    .ai-bubble {
      max-width: 84%; padding: 9px 12px; border-radius: 14px; font-size: 13.5px;
      line-height: 1.5; white-space: pre-wrap; word-break: break-word;
      background: #fff; border: 1px solid #f0e3d3; align-self: flex-start; border-bottom-left-radius: 4px;
    }
    .ai-bubble.me { background: #8a3324; color: #fff; border-color: #8a3324; align-self: flex-end; border-bottom-right-radius: 4px; }
    .ai-bubble.typing { font-style: italic; color: #a08b74; }
    .ai-chips { display: flex; flex-wrap: wrap; gap: 6px; padding: 9px 12px; border-top: 1px solid #f3e9da; }
    .ai-chips button {
      font-size: 12px; padding: 5px 11px; border-radius: 999px; cursor: pointer;
      border: 1px solid #e8d5bd; background: #fff; color: #8a3324; font-weight: 600;
    }
    .ai-chips button:hover { background: #ffedd5; }
    .ai-input { display: flex; gap: 8px; padding: 10px 12px; border-top: 1px solid #f3e9da; }
    .ai-input input { flex: 1; padding: 9px 11px; border: 1px solid #e2d3bd; border-radius: 10px; font: inherit; font-size: 13.5px; }
    .ai-input input:focus { outline: 2px solid #f4c48a; }
    .ai-input button {
      padding: 9px 16px; border: 0; border-radius: 10px; cursor: pointer;
      background: #8a3324; color: #fff; font-weight: 700; font-size: 13.5px;
    }
    .ai-input button:disabled { opacity: .45; cursor: not-allowed; }
  `],
})
export class AiChatWidgetComponent implements OnInit, OnDestroy {

  private readonly aiChat = inject(AiChatService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  @ViewChild('scrollMe') private scrollMe?: ElementRef<HTMLDivElement>;

  readonly visible = signal(false);
  readonly open = signal(false);
  readonly loading = signal(false);
  readonly messages = signal<ChatMessage[]>([
    {
      role: 'assistant',
      text: 'Vanakkam! 🙏 I\'m GK Assistant. I can check today\'s dishes & prices, '
        + 'your last order, and your table booking. What would you like?',
    },
  ]);

  readonly chips = [
    'Chef specials today',
    'Show veg dishes',
    'Track my last order',
    'My table booking',
    'Is Chicken Dum Biryani available?',
  ];

  input = '';
  private subscription?: Subscription;

  ngOnInit(): void {
    this.refreshVisibility();
    this.subscription = this.router.events
      .pipe(filter(e => e instanceof NavigationEnd))
      .subscribe(() => this.refreshVisibility());
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }

  private refreshVisibility(): void {
    this.visible.set(this.auth.hasAnyRole(['CUSTOMER']));
    if (!this.visible()) this.open.set(false);
  }

  toggle(): void {
    this.open.set(!this.open());
    if (this.open()) this.scrollDown();
  }

  send(raw?: string): void {
    const text = (raw ?? this.input).trim();
    if (!text || this.loading()) return;
    this.input = '';

    const history: AiChatTurn[] = this.messages()
      .slice(-8)
      .map(m => ({ role: m.role, content: m.text }));

    this.messages.update(msgs => [...msgs, { role: 'user', text }]);
    this.loading.set(true);
    this.scrollDown();

    this.aiChat.chat(text, history).subscribe({
      next: reply => {
        this.loading.set(false);
        this.messages.update(msgs => [...msgs, { role: 'assistant', text: reply }]);
        this.scrollDown();
      },
      error: () => {
        this.loading.set(false);
        this.messages.update(msgs => [...msgs, {
          role: 'assistant',
          text: 'Sorry, I couldn\'t reach the assistant right now. '
            + 'Please check the Menu / My Orders pages, or try again in a minute.',
        }]);
        this.scrollDown();
      },
    });
  }

  private scrollDown(): void {
    setTimeout(() => {
      const el = this.scrollMe?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    }, 60);
  }
}
