
import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { AiChatWidgetComponent } from './core/components/ai-chat-widget.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, AiChatWidgetComponent],
  template: `
    <router-outlet></router-outlet>
    <app-ai-chat-widget></app-ai-chat-widget>
  `
})
export class App {}
