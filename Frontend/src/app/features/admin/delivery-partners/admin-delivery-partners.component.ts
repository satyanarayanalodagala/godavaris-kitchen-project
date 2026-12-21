import { CommonModule } from '@angular/common';
import { Component, OnInit, OnDestroy, DestroyRef, inject, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, map } from 'rxjs';
import { AdminDeliveryPartnersService } from '../../../core/services/admin-delivery-partners.service';
import { AdminDeliveryPartner } from '../../../core/models/admin-delivery-partners.models';

@Component({
  selector: 'app-admin-delivery-partners',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin-delivery-partners.component.html',
  styleUrl: './admin-delivery-partners.component.css'
})
export class AdminDeliveryPartnersComponent implements OnInit, OnDestroy {
  private readonly api = inject(AdminDeliveryPartnersService);
  private readonly destroyRef = inject(DestroyRef);
  partners = signal<AdminDeliveryPartner[]>([]);
  busy = signal(false);
  loadFailed = signal(false);
  selected = signal<AdminDeliveryPartner | null>(null);
  mode = signal<'details' | 'create' | 'edit' | null>(null);
  search = signal('');
  status = signal('all');
  sort = signal('az');
  rows = signal(15);
  page = signal(1);
  toast = signal<{ message: string; error: boolean } | null>(null);
  private timer: ReturnType<typeof setTimeout> | null = null;
  form = { fullName: '', email: '', phone: '', password: '' };
  showPassword = false;
  total = computed(() => this.partners().length);
  active = computed(() => this.partners().filter(p => p.active).length);
  inactive = computed(() => this.total() - this.active());
  newThisMonth = computed(() => {
    const now = new Date();
    return this.partners().filter(p => {
      if (!p.createdAt) return false;
      const date = new Date(p.createdAt);
      return date.getMonth() === now.getMonth() && date.getFullYear() === now.getFullYear();
    }).length;
  });
  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    const status = this.status();
    return this.partners().filter(p =>
      (status === 'all' || p.active === (status === 'active')) &&
      [p.fullName, p.email, p.phone || '', String(p.id)].some(v => v.toLowerCase().includes(q))
    ).sort((a,b) => this.sort() === 'new' ? (b.createdAt || '').localeCompare(a.createdAt || '') :
      this.sort() === 'za' ? b.fullName.localeCompare(a.fullName) : a.fullName.localeCompare(b.fullName));
  });
  pages = computed(() => Math.max(1, Math.ceil(this.filtered().length / this.rows())));
  currentPage = computed(() => Math.min(this.page(), this.pages()));
  visible = computed(() => this.filtered().slice((this.currentPage()-1)*this.rows(), this.currentPage()*this.rows()));
  ngOnInit() { this.refresh(); }
  ngOnDestroy() { if (this.timer !== null) clearTimeout(this.timer); }
  notify(message: string, error = false) {
    if (this.timer !== null) clearTimeout(this.timer);
    this.toast.set({message,error});
    this.timer = setTimeout(() => { this.toast.set(null); this.timer = null; }, 5000);
  }
  private error(e: any) { this.notify(e?.error?.message || e?.message || 'Request failed.', true); }
  refresh() {
    if (this.busy()) return;
    this.busy.set(true); this.loadFailed.set(false);
    this.api.list().pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.busy.set(false))).subscribe({
      next: data => { this.partners.set(data); this.page.set(1);
        const selected = this.selected();
        if (selected) { const fresh = data.find(p => p.id === selected.id); if (fresh) this.selected.set(fresh); else this.close(); }
      },
      error: e => { this.loadFailed.set(true); this.error(e); }
    });
  }
  filter(value: string) { this.status.set(value); this.page.set(1); }
  resetFilters() { this.search.set(''); this.status.set('all'); this.sort.set('az'); this.rows.set(15); this.page.set(1); }
  initials(p: AdminDeliveryPartner) { return p.fullName.trim().split(/\s+/).slice(0,2).map(v=>v[0]).join('').toUpperCase(); }
  view(p: AdminDeliveryPartner) {
    if (this.busy()) return;
    this.busy.set(true);
    this.api.getById(p.id).pipe(takeUntilDestroyed(this.destroyRef), finalize(()=>this.busy.set(false))).subscribe({
      next: data => { this.selected.set(data); this.mode.set('details'); }, error: e=>this.error(e)
    });
  }
  add() {
    this.selected.set(null); this.form = {fullName:'',email:'',phone:'',password:''};
    this.showPassword = false; this.mode.set('create');
  }
  edit(p: AdminDeliveryPartner) {
    this.selected.set(p); this.form = {fullName:p.fullName,email:p.email,phone:p.phone || '',password:''};
    this.mode.set('edit');
  }
  close() { this.mode.set(null); this.selected.set(null); this.form.password = ''; this.showPassword = false; }
  private upsert(p: AdminDeliveryPartner) {
    this.partners.update(items => items.some(x=>x.id===p.id) ? items.map(x=>x.id===p.id?p:x) : [...items,p]);
    this.selected.set(p); this.mode.set('details');
  }
  save() {
    if (this.busy()) return;
    const body = { fullName:this.form.fullName.trim(), email:this.form.email.trim().toLowerCase(), phone:this.form.phone.trim().replace(/[\s()-]/g, '') };
    if (body.fullName.length<2 || body.fullName.length>100 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(body.email) || !/^\+?\d{10,14}$/.test(body.phone)) {
      this.notify('Enter a valid name, email and mobile number.', true); return;
    }
    const creating = this.mode()==='create';
    if (!creating && (this.mode()!=='edit' || !this.selected())) return;
    if (creating && (this.form.password.length<6 || this.form.password.length>100)) {
      this.notify('Enter a password of 6–100 characters.',true); return;
    }
    const request = creating ? this.api.create({...body,password:this.form.password}) : this.api.update(this.selected()!.id,body).pipe(map(partner => ({partner, message: 'Delivery partner details updated successfully.'})));
    this.busy.set(true);
    request.pipe(takeUntilDestroyed(this.destroyRef),finalize(()=>this.busy.set(false))).subscribe({
      next:({partner,message})=>{this.form.password='';this.upsert(partner);this.notify(message || 'Delivery partner saved successfully.', /failed/i.test(message));},
      error:e=>this.error(e)
    });
  }
  resend(p: AdminDeliveryPartner) {
    if (this.busy() || !p.active || !window.confirm('Send a new appointment email to '+p.email+'?')) return;
    this.busy.set(true);
    this.api.resendAppointmentEmail(p.id).pipe(takeUntilDestroyed(this.destroyRef),finalize(()=>this.busy.set(false))).subscribe({
      next:message=>this.notify(message || 'Appointment email sent successfully.'),
      error:e=>this.error(e)
    });
  }
  toggle(p: AdminDeliveryPartner) {
    if (this.busy() || !window.confirm((p.active?'Deactivate ':'Activate ')+p.fullName+'?')) return;
    this.busy.set(true);
    this.api.changeStatus(p.id,!p.active).pipe(takeUntilDestroyed(this.destroyRef),finalize(()=>this.busy.set(false))).subscribe({
      next:data=>{this.upsert(data);this.notify('Account '+(data.active?'activated':'deactivated')+' successfully.');},
      error:e=>this.error(e)
    });
  }
}
