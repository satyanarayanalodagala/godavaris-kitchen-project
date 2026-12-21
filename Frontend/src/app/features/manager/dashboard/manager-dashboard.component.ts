import { Component, OnInit, OnDestroy, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom, timeout } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { environment } from '../../../../environments/environment';
import { dashboardPanels, navIcons, Field, Panel, statuses, today } from './manager-dashboard.config';

type NoticeArea = 'form' | 'table' | 'export';
interface OperationNotice { message: string; error: boolean; }
interface View { panel: Panel; filters: Record<string,any>; form: Record<string,any>; data: any; loading: boolean; saving: boolean; error: string; search: string; page: number; reloading: boolean; notices: Partial<Record<NoticeArea, OperationNotice>>; }
@Component({
  selector:'app-manager-dashboard', standalone:true, imports:[CommonModule,FormsModule],
  templateUrl:'./manager-dashboard.component.html',styleUrls:['./manager-dashboard.component.css']
})
export class ManagerDashboardComponent implements OnInit, OnDestroy {
  private cdr=inject(ChangeDetectorRef);
  private readonly moneyFormat = new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'});
  private readonly numberFormat = new Intl.NumberFormat('en-IN',{maximumFractionDigits:1});
  private readonly dateFormat = new Intl.DateTimeFormat('en-IN',{weekday:'long',day:'numeric',month:'long',year:'numeric',timeZone:'Asia/Kolkata'});
  private readonly emptyEntries: [string, any][] = [];
  private readonly resultCache = new WeakMap<object, {metrics: [string,any][]; objects: [string,any][]; arrays: [string,any[]][]}>();
  private readonly listCache = new WeakMap<any[], {section:string; columns:string[]; index?:string[]; query:string; filtered:any[]; page:number; visible:any[]}>();
  private readonly chartMaxCache = new WeakMap<any[],number>();
  private destroyed=false;
  private readonly noticeDuration=5000;
  private readonly noticeTimers=new Map<OperationNotice,ReturnType<typeof setTimeout>>();
  private ticketErrorTimer?: ReturnType<typeof setTimeout>;
  lastDashboardUpdate: Date|null=null;
  ngOnDestroy(){this.destroyed=true;this.clearAllNoticeTimers();this.clearTicketError();}
  private updateView(){if(!this.destroyed)this.cdr.markForCheck();}
  private http=inject(HttpClient); private auth=inject(AuthService);
  private apiBase=environment.apiBaseUrl.replace(/\/$/,'')+'/api';
  private base=this.apiBase+'/manager';
  sections=Object.keys(dashboardPanels); active='Dashboard'; icons=navIcons; views:View[]=[];
  selected:any=null; selectedTitle='';
  ticket:any=null; ticketForm:any={}; ticketStatuses=statuses.split('|'); ticketBusy=false;
  ticketError=''; private ticketView:View|null=null;
  exportBusy=false;
  ngOnInit(){this.open('Dashboard');}
  // Only the overview dashboard uses automatic dates. Every detail page
  // requires the manager to select dates explicitly, including entry forms.
  private defaults(fields:Field[]=[], dashboardDates=false){
    return Object.fromEntries(fields.map(f=>[
      f.key, f.type==='date' ? (dashboardDates ? today() : '') : f.value??''
    ]));
  }
  hasDateFilters(v:View):boolean{
    return (v.panel.filters??[]).some(f=>f.type==='date');
  }
  dateFiltersReady(v:View):boolean{
    return (v.panel.filters??[]).every(f=>f.type!=='date'||!f.required||!!v.filters[f.key]);
  }
  private loadIfReady(v:View){
    if(!this.dateFiltersReady(v)){
      v.data=null;v.error='';v.page=0;v.search='';
      this.updateView();
      return;
    }
    void this.load(v);
  }
  open(section:string, focusPath?:string){
    if(!dashboardPanels[section])return;
    this.clearAllNoticeTimers();
    this.clearTicketError();
    this.active=section;
    this.selected=null;
    this.selectedTitle='';
    this.ticket=null;
    this.ticketView=null;
    this.ticketError='';
    this.profileOpen=false;
    this.alertsOpen=false;
    const panels=[...dashboardPanels[section]];
    // Shortcut buttons show the relevant panel first, without changing the
    // normal sidebar order or the shared configuration.
    if(focusPath){
      const index=panels.findIndex(panel=>panel.path===focusPath);
      if(index>0)panels.unshift(...panels.splice(index,1));
    }
    this.views=panels.map(panel=>({
      panel,filters:this.defaults(panel.filters,section==='Dashboard'),form:this.defaults(panel.form),
      data:null,loading:false,saving:false,error:'',search:'',page:0,reloading:false,notices:{}
    }));
    if(section==='Dashboard'){
      this.lastDashboardUpdate=null;
      this.trendRange='7';
      this.topLimit='3';
    }
    this.views.forEach(v=>this.loadIfReady(v));
    if(section==='Dashboard')void this.loadMenuImages();
    this.updateView();
    if(typeof window!=='undefined')window.scrollTo(0,0);
  }
  backToDashboard(){this.open('Dashboard');}
  openCard(card:{section:string;path:string}){this.open(card.section,card.path);}
  get refreshing(){return this.views.some(v=>v.loading||v.saving);}
  refresh(){
    if(this.refreshing||this.ticketBusy||this.exportBusy)return;
    this.selected=null;
    this.clearAllNoticeTimers();
    this.views.forEach(v=>{
      v.notices={};
      for(const f of v.panel.filters??[]){
        if(f.type==='date')v.filters[f.key]=this.active==='Dashboard'?today():'';
      }
      for(const f of v.panel.form??[]){
        if(f.type==='date')v.form[f.key]='';
      }
      this.loadIfReady(v);
    });
    if(this.active==='Dashboard')void this.loadMenuImages();
    this.updateView();
  }
  private params(values:Record<string,any>){let p=new HttpParams();for(const [k,v] of Object.entries(values))if(v!==''&&v!=null)p=p.set(k,String(v));return p;}
  private body(values:Record<string,any>){return Object.fromEntries(Object.entries(values).filter(([,v])=>v!==''&&v!=null));}
  error(e:any){
    if(e?.name==='TimeoutError')return 'Request timed out. Check that the backend is running and retry.';
    if(e?.status===0)return 'Cannot reach the backend. Check the API URL, connection and CORS configuration.';
    if(e?.status===401)return 'Session expired or missing. Please sign in again.';
    if(e?.status===403)return 'Access denied. Check manager role permissions.';
    if(e?.status===404)return 'API endpoint not found.';
    return typeof e?.error?.message==='string'?e.error.message:e?.message||'Request failed. Please try again.';
  }
  // Keep feedback with the operation that generated it, not the page header.
  noticeId(v:View,area:NoticeArea){return this.id(v)+'-notice-'+area;}
  clearNotice(v:View,area:NoticeArea){
    const notice=v.notices[area];
    if(notice){
      clearTimeout(this.noticeTimers.get(notice));
      this.noticeTimers.delete(notice);
    }
    delete v.notices[area];
  }
  private clearAllNoticeTimers(){
    for(const timer of this.noticeTimers.values())clearTimeout(timer);
    this.noticeTimers.clear();
  }
  private clearTicketError(){
    clearTimeout(this.ticketErrorTimer);
    this.ticketErrorTimer=undefined;
    this.ticketError='';
  }
  private showTicketError(message:string){
    this.clearTicketError();
    this.ticketError=message;
    this.ticketErrorTimer=setTimeout(()=>{
      this.clearTicketError();
      this.updateView();
    },this.noticeDuration);
    this.updateView();
  }
  private notify(v:View,area:NoticeArea,message:string,error=false){
    if(this.destroyed||!this.views.includes(v))return;
    this.clearNotice(v,area);
    const notice:OperationNotice={message,error};
    v.notices[area]=notice;
    this.noticeTimers.set(notice,setTimeout(()=>{
      this.noticeTimers.delete(notice);
      if(this.destroyed||v.notices[area]!==notice)return;
      delete v.notices[area];
      this.updateView();
    },this.noticeDuration));
    this.updateView();
    // Only reveal this local notice if it is outside the current viewport.
    // Never navigate to another panel or scroll to the top after a mutation.
    setTimeout(()=>{
      if(this.destroyed||!this.views.includes(v)||v.notices[area]!==notice||typeof document==='undefined')return;
      document.getElementById(this.noticeId(v,area))?.scrollIntoView({block:'nearest',inline:'nearest'});
    },50);
  }
  async load(v:View,scroll=false,preserve=false){
    if(v.loading)return;
    if(v.filters['startDate']&&v.filters['endDate']&&v.filters['startDate']>v.filters['endDate']){v.error='Start date must be on or before end date.';return;}
    for(const f of v.panel.filters||[]){const val=v.filters[f.key];if(f.required&&(val==null||String(val).trim()==='')){v.error=f.label+' is required.';return;}if(f.type==='number'&&(!Number.isInteger(Number(val))||Number(val)<(f.min??0)||Number(val)>(f.max??Infinity))){v.error='Invalid '+f.label;return;}}
    v.loading=true;v.reloading=preserve;v.error='';if(!preserve)v.page=0;this.updateView();
    try {const response:any=await firstValueFrom(this.http.get(v.panel.apiPath?this.apiBase+v.panel.apiPath:this.base+v.panel.path,{params:this.params(v.filters)}).pipe(timeout(15000)));
      if(response==null||typeof response!=='object')throw new Error('Unexpected API response.');
      if(this.active==='Dashboard'&&this.views.includes(v)){
        const fields:Record<string,string[]>={
          '/dashboard/daily-orders':['totalDailyOrders','statusBreakdown'],
          '/dashboard/total-revenue':['netRevenue'],
          '/dashboard/table-occupancy':['reservationStatusBreakdown'],
          '/staff/attendance-shifts':['presentStaffCount'],
          '/analytics/delivery-performance':['currentlyOutForDelivery'],
          '/dashboard/average-rating':['overallAverageRating','totalReviewsCount'],
          '/analytics/revenue-trends':['trends'],
          '/analytics/top-selling-items':['topSellingItems']
        };
        if((fields[v.panel.path]||[]).some(key=>!(key in response)))throw new Error('Unexpected dashboard response. Check the API configuration.');
      }
      v.data=v.panel.apiPath==='/menu'?{items:Array.isArray(response?.data)?response.data:[]}:response;
      if(preserve&&v.panel.table&&Array.isArray(v.data[v.panel.table])){
        const count=this.rows(v,v.data[v.panel.table]).length;
        v.page=Math.min(v.page,Math.max(0,Math.ceil(count/10)-1));
      }
      if(scroll&&this.views.includes(v))setTimeout(()=>document.getElementById(this.id(v))?.scrollIntoView({behavior:'smooth',block:'start'}),50);}
    catch(e){if(!preserve)v.data=null;v.error=this.error(e);}
    finally{v.loading=false;v.reloading=false;if(this.active==='Dashboard'&&this.views.includes(v)&&!this.refreshing)this.lastDashboardUpdate=new Date();this.updateView();}
  }
  async save(v:View){
    if(v.saving||v.loading)return;
    this.clearNotice(v,'form');
    for(const f of v.panel.form||[]){
      const val=v.form[f.key];
      if(f.required&&(val==null||String(val).trim()==='')){
        this.notify(v,'form',f.label+' is required.',true);return;
      }
      if(f.type==='number'&&val!==''&&val!=null){
        const n=Number(val);
        if(!Number.isFinite(n)||(f.min!==undefined&&n<f.min)||(f.max!==undefined&&n>f.max)){
          this.notify(v,'form','Invalid '+f.label,true);return;
        }
        v.form[f.key]=n;
      }
    }
    v.saving=true;
    try{
      await firstValueFrom(this.http.post(this.base+v.panel.path,this.body(v.form)).pipe(timeout(15000)));
      v.form=this.defaults(v.panel.form);
      const refreshRecords=this.views.includes(v)&&this.dateFiltersReady(v);
      if(refreshRecords)await this.load(v,false,true);
      this.notify(v,'form',refreshRecords&&v.error?'Saved successfully. Could not refresh records. Please retry loading.':'Saved successfully.');
    }catch(e){this.notify(v,'form',this.error(e),true);}
    finally{v.saving=false;this.updateView();}
  }
  async export(v:View,format:'PDF'|'CSV'){
    if(this.exportBusy)return;
    this.clearNotice(v,'export');
    if(!this.dateFiltersReady(v)){this.notify(v,'export','Select the start and end dates before exporting.',true);return;}
    if(v.filters['startDate']>v.filters['endDate']){this.notify(v,'export','Invalid date range.',true);return;}
    this.exportBusy=true;
    try{
      const b=await firstValueFrom(this.http.get(this.base+'/reports/export',{params:this.params({...v.filters,format}),responseType:'blob'}).pipe(timeout(30000)));
      const url=URL.createObjectURL(b);
      const a=document.createElement('a');a.href=url;a.download='manager-report.'+format.toLowerCase();a.click();
      setTimeout(()=>URL.revokeObjectURL(url),1000);
      this.notify(v,'export',format+' report download started.');
    }catch(e){this.notify(v,'export',this.error(e),true);}
    finally{this.exportBusy=false;this.updateView();}
  }
  editTicket(v:View,row:any){
    if(this.ticketBusy)return;
    this.ticketView=v;this.clearNotice(v,'table');this.clearTicketError();
    this.ticket=row;this.ticketForm={status:row.status,assignedTo:row.assignedTo??'',resolutionNotes:row.resolutionNotes??''};
  }
  closeTicket(){
    if(this.ticketBusy)return;
    this.ticket=null;this.ticketView=null;this.clearTicketError();
  }
  async updateTicket(){
    if(!this.ticket||!this.ticketView||this.ticketBusy)return;
    const ticketId=this.ticket.id, v=this.ticketView;
    this.clearTicketError();this.ticketBusy=true;
    if(!this.ticketForm.status){this.showTicketError('Status is required.');this.ticketBusy=false;return;}
    try{
      await firstValueFrom(this.http.put(this.base+'/support/tickets/'+ticketId+'/status',this.body(this.ticketForm)).pipe(timeout(15000)));
      if(this.ticketView===v&&this.ticket?.id===ticketId){this.ticket=null;this.ticketView=null;}
      if(this.views.includes(v)){
        await this.load(v,false,true);
        this.notify(v,'table',v.error?'Ticket updated. Could not refresh tickets. Please retry loading.':'Ticket updated.');
      }
    }catch(e){
      if(this.ticketView===v&&this.ticket?.id===ticketId)this.showTicketError(this.error(e));
    }finally{this.ticketBusy=false;this.updateView();}
  }
  id(v:View){return 'result-'+v.panel.path.replace(/\W/g,'-');}
  label(key:string){return key.replace(/([a-z0-9])([A-Z])/g,'$1 $2').replace(/_/g,' ').replace(/^./,s=>s.toUpperCase());}
  private formatClock(hours:string,minutes:string,seconds?:string):string {
    const hour=Number(hours);
    return String(hour%12||12).padStart(2,'0')+':'+minutes+(seconds!==undefined?':'+seconds:'')+(hour>=12?' PM':' AM');
  }
  format(key:string,value:any):string {
    if(value==null||value==='')return '—';
    if(typeof value==='boolean')return value?'Yes':'No';
    if(typeof value==='number'&&key==='refundProcessingDays')return value+' '+(value===1?'day':'days');
    if(typeof value==='number'&&/revenue|amount|expense|profit|refund|tax|discount|orderValue|fees|grossValue|gst|netSales|price|charge/i.test(key)&&!/count|percentage|percent/i.test(key))return this.moneyFormat.format(value);
    if(typeof value==='number'&&/percentage|percent/i.test(key))return value.toFixed(1)+'%';
    if(typeof value==='string'){
      const timestamp=value.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?(Z|[+-]\d{2}:?\d{2})?$/);
      if(timestamp){
        if(timestamp[7]){
          const date=new Date(value.replace(' ','T'));
          if(!Number.isNaN(date.getTime()))return new Intl.DateTimeFormat('en-GB',{day:'2-digit',month:'short',year:'numeric',hour:'2-digit',minute:'2-digit',second:'2-digit',hour12:true,timeZone:'Asia/Kolkata'}).format(date).replace(/\b(am|pm)\b/gi,m=>m.toUpperCase());
        }else{
          const months=['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
          const month=months[Number(timestamp[2])-1];
          if(month)return `${timestamp[3]} ${month} ${timestamp[1]}, ${this.formatClock(timestamp[4],timestamp[5],timestamp[6])}`;
        }
      }
      const clock=value.match(/^(\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?$/);
      if(clock&&Number(clock[1])<24&&Number(clock[2])<60)return this.formatClock(clock[1],clock[2],clock[3]);
      if(/^\d{4}-\d{2}-\d{2}$/.test(value))return value.split('-').reverse().join('-');
    }
    if(typeof value==='string'&&(/^(?:data:|blob:)/i.test(value)))return 'Media attached';
    if(typeof value==='object'){
      return JSON.stringify(value,(k,v)=>typeof v==='string'&&(/^(?:data:|blob:)/i.test(v)||v.length>2000)?'[Long value omitted]':v);
    }
    return String(value).replace(/^(?:[A-Z_]+)$/g,s=>s.replace(/_/g,' '));
  }
  // Cache server result groups by response identity. Angular must not rebuild
  // the nested table/form views on each change-detection cycle.
  private groups(data:any){
    if(!data||typeof data!=='object')return null;
    let groups=this.resultCache.get(data);
    if(!groups){
      groups={metrics:[],objects:[],arrays:[]};
      for(const [key,value] of Object.entries(data)){
        if(Array.isArray(value))groups.arrays.push([key,value]);
        else if(value!==null&&typeof value==='object')groups.objects.push([key,value]);
        else groups.metrics.push([key,value]);
      }
      this.resultCache.set(data,groups);
    }
    return groups;
  }
  metrics(data:any){return this.groups(data)?.metrics??this.emptyEntries;}
  objects(data:any){return this.groups(data)?.objects??this.emptyEntries;}
  arrays(data:any):[string,any[]][]{return this.groups(data)?.arrays??[];}

  private listState(rows:any[]){
    let state=this.listCache.get(rows);
    if(!state||state.section!==this.active){
      const first=rows[0];
      const isObject=first!==null&&typeof first==='object';
      const columns=this.active==='Menu Management'&&isObject&&'name' in first
        ? ['id','name','category','price','available','outOfStock','preparationTime']
        : isObject?Object.keys(first).filter(k=>typeof first[k]!=='object'||first[k]===null).slice(0,7):[];
      state={section:this.active,columns,query:'',filtered:rows,page:-1,visible:[]};
      this.listCache.set(rows,state);
    }
    return state;
  }
  private searchText(row:any):string{
    if(row==null)return '';
    if(typeof row!=='object')return String(row).slice(0,1000).toLowerCase();
    return Object.entries(row).filter(([key,value])=>
      !/image|photo|thumbnail|base64|binary|password|token/i.test(key)&&
      (typeof value==='string'||typeof value==='number'||typeof value==='boolean'))
      .map(([,value])=>String(value).slice(0,1000)).join(' ').toLowerCase();
  }
  rows(v:View,rows:any[]){
    const state=this.listState(rows);
    const q=v.search.toLowerCase().trim();
    if(q!==state.query){
      if(q&&!state.index)state.index=rows.map(row=>this.searchText(row));
      state.filtered=q?rows.filter((_,i)=>state.index![i].includes(q)):rows;
      state.query=q;state.page=-1;
    }
    return state.filtered;
  }
  visibleRows(v:View,rows:any[]){
    const filtered=this.rows(v,rows), state=this.listState(rows);
    if(state.page!==v.page){
      state.visible=filtered.slice(v.page*10,v.page*10+10);
      state.page=v.page;
    }
    return state.visible;
  }
  columns(rows:any[]){return this.listState(rows).columns;}
  trackEntry(_index:number,entry:[string,any]){return entry[0];}
  trackCard(_index:number,card:{path:string}){return card.path;}
  trackIndex(index:number){return index;}
  trackStatus(_index:number,item:{key:string}){return item.key;}
  detail(title:string,row:any){this.selectedTitle=title;this.selected=row;}
  chartValue(row:any){return Number(row.timeSlot?row.orderCount:row.itemName?row.unitsSold:row.revenue??row.orderCount??0);}
  chartWidth(rows: any[], row: any): number {
    const cachedMax = this.chartMaxCache.get(rows);
    const max: number = cachedMax ?? rows.reduce<number>(
      (m, r) => Math.max(m, this.chartValue(r) || 0),
      1
    );
    this.chartMaxCache.set(rows, max);
    return (Math.max(0, this.chartValue(row) || 0) / max) * 100;
  }

  profileOpen=false; alertsOpen=false;
  trendRange='7'; topLimit='3';
  menuImages:Record<string,string>={};
  private getBlock(path:string){return this.views.find(v=>v.panel.path===path);}
  block(path:string):any{return this.getBlock(path)?.data??null;}
  blockError(path:string):string{return this.getBlock(path)?.error??'';}
  blockLoading(path:string):boolean{return this.getBlock(path)?.loading??false;}
  number(value:any):string{return value==null||value===''||!Number.isFinite(Number(value))?'—':this.numberFormat.format(Number(value));}
  currency(value:any):string{return value==null||value===''||!Number.isFinite(Number(value))?'—':this.moneyFormat.format(Number(value));}
  get reservationCount():number|null{
    const data=this.block('/dashboard/table-occupancy');
    if(!data||!data.reservationStatusBreakdown)return null;
    return Object.values(data.reservationStatusBreakdown||{}).map(n=>Number(n||0)).reduce((sum,n)=>sum+n,0);
  }
  get cards(){
    const orders=this.block('/dashboard/daily-orders'), revenue=this.block('/dashboard/total-revenue'),
      staff=this.block('/staff/attendance-shifts'), delivery=this.block('/analytics/delivery-performance'), rating=this.block('/dashboard/average-rating');
    return [
      {label:"Today's Orders",value:this.number(orders?.totalDailyOrders),note:'Orders placed today',tone:'blue',icon:this.icons['Orders'],section:'Orders',path:'/dashboard/daily-orders'},
      {label:"Today's Revenue",value:this.currency(revenue?.netRevenue),note:'Net revenue today',tone:'green',icon:'M3 6c0-5 18-5 18 0v12c0 5-18 5-18 0zM3 6c0 5 18 5 18 0M3 12c0 5 18 5 18 0',section:'Reports & Analytics',path:'/dashboard/total-revenue'},
      {label:'Reservations',value:this.number(this.reservationCount),note:'All statuses today',tone:'orange',icon:this.icons['Reservations'],section:'Reservations',path:'/dashboard/table-occupancy'},
      {label:'Active Staff',value:this.number(staff?.presentStaffCount),note:'Present / late today',tone:'purple',icon:this.icons['Staff Management'],section:'Staff Management',path:'/staff/attendance-shifts'},
      {label:'Active Deliveries',value:this.number(delivery?.currentlyOutForDelivery),note:'Currently out for delivery',tone:'sky',icon:'M3 16h9V6H3zM12 10h5l4 4v2h-9M6 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4M18 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4',section:'Orders',path:'/analytics/delivery-performance'},
      {label:'Avg. Rating',value:rating?.overallAverageRating!=null?this.number(rating.overallAverageRating)+' ★':'—',note:rating?this.number(rating.totalReviewsCount)+' reviews':'Customer ratings',tone:'rose',icon:'M12 2l3 6 7 1-5 5 1 7-6-3-6 3 1-7-5-5 7-1z',section:'Customers & Support',path:'/dashboard/average-rating'}
    ];
  }
  get dashboardLoaded(){return this.views.filter(v=>!v.loading&&!v.error&&v.data!==null).length;}
  get dashboardFailed(){return this.views.filter(v=>!!v.error);}
  retryFailed(){this.dashboardFailed.forEach(v=>void this.load(v));}
  get dashboardDate(){return this.dateFormat.format(new Date());}
  get detailViews():View[]{return this.active==='Dashboard'?[]:this.views;}
  get plotLabelStep():number{return Math.max(1,Math.ceil(this.trendRows.length/6));}
  get trendRows():any[]{const rows=this.block('/analytics/revenue-trends')?.trends;return Array.isArray(rows)?rows:[];}
  get chartMax():number{const max=Math.max(0,...this.trendRows.map(r=>Number(r.revenue)||0));return max?Math.ceil(max/4/Math.pow(10,Math.floor(Math.log10(max/4))))*Math.pow(10,Math.floor(Math.log10(max/4)))*4:4;}
  get axisTicks():number[]{return [4,3,2,1,0].map(n=>this.chartMax*n/4);}
  get plotted(){const rows=this.trendRows;return rows.map((r,i)=>({x:54+(rows.length===1?0:i*466/(rows.length-1)),y:154-(Number(r.revenue)||0)/this.chartMax*128,label:String(r.label),value:r.revenue}));}
  get linePoints():string{return this.plotted.map(p=>p.x+','+p.y).join(' ');}
  get areaPoints():string{return this.plotted.length?'54,154 '+this.linePoints+' '+this.plotted[this.plotted.length-1].x+',154':'';}
  tick(value:number):string{return value>=1000?'₹'+(value/1000).toLocaleString('en-IN',{maximumFractionDigits:1})+'K':'₹'+value;}
  trendLabel(value:string):string{return value.length===10?value.slice(8)+'/'+value.slice(5,7):value.slice(0,7);}
  async changeTrend(value:string){this.trendRange=value;const v=this.getBlock('/analytics/revenue-trends');if(v){v.filters={'period':value==='12M'?'MONTHLY':'DAILY','limit':value==='12M'?12:Number(value)};await this.load(v);}}
  async changeTop(value:string){this.topLimit=value;const v=this.getBlock('/analytics/top-selling-items');if(v){v.filters={'limit':Number(value)};await this.load(v);}}
  get bestDishes():any[]{const rows=this.block('/analytics/top-selling-items')?.topSellingItems;return Array.isArray(rows)?rows:[];}
  async loadMenuImages(){try{const r:any=await firstValueFrom(this.http.get(this.apiBase+'/menu').pipe(timeout(15000)));const list=Array.isArray(r?.data)?r.data:[];this.menuImages=Object.fromEntries(list.filter((x:any)=>x.id!=null&&typeof x.imageUrl==='string'&&x.imageUrl.length>0).map((x:any)=>[String(x.id),x.imageUrl]));}catch{this.menuImages={};}finally{this.updateView();}}
  dishImage(row:any):string{return this.menuImages[String(row.menuId)]??'';}
  get statusRows(){const m=this.block('/dashboard/daily-orders')?.statusBreakdown??{};const colors=['#10aa75','#198ad4','#eda21a','#8b63c6','#59b8d5','#a4aab1','#d45959'];const known=['PLACED','CONFIRMED','PREPARING','READY','OUT_FOR_DELIVERY','DELIVERED','CANCELLED'];return Object.entries(m).filter(([,v])=>Number(v)>0).map(([key,value],i)=>({key,count:Number(value),color:colors[known.includes(key)?known.indexOf(key):i%colors.length]}));}
  get statusTotal():number{return this.statusRows.reduce((a,r)=>a+r.count,0);}
  get donutGradient():string{if(!this.statusTotal)return '#e7edf4';let n=0;return 'conic-gradient('+this.statusRows.map(r=>{const start=n;n+=r.count/this.statusTotal*100;return r.color+' '+start+'% '+n+'%';}).join(',')+')';}
  percentage(count:number):number{return this.statusTotal?Math.round(count/this.statusTotal*100):0;}
  logout(){this.auth.logout();}

}
