import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

@Component({
  selector:'app-admin-pending', standalone:true, imports:[RouterLink],
  template: `<section class="pending"><small>ADMIN PORTAL</small><h1>{{title}}</h1>
    <p>This module is not implemented yet. It will be connected to its backend in its own development step.</p>
    <a routerLink="/admin/dashboard">← Back to Dashboard</a></section>`,
  styles:[`.pending{padding:32px;background:#fffaf2;border:1px solid #e4dbcc;border-radius:16px}
    h1{font:700 29px Georgia,serif;color:#073b2a;margin:12px 0}p{color:#687266}
    a{display:inline-block;margin-top:12px;color:#073b2a;font-weight:700}`]
})
export class AdminPendingComponent {
  readonly title = inject(ActivatedRoute).snapshot.data['title'] as string;
}
