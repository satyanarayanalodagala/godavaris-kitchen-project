export interface Field {
  key: string; label: string; type?: string; options?: string[];
  required?: boolean; min?: number; max?: number; value?: any;
}
export interface Panel {
  title: string; path: string; filters?: Field[];
  form?: Field[]; formTitle?: string; table?: string; chart?: string; apiPath?: string; exportReport?: boolean;
}
export const field = (key: string, label: string, type = 'text', required = false, value: any = '', min?: number, max?: number): Field =>
  ({key,label,type,required,value,min,max});
export const select = (key: string, label: string, options: string, value = '', required = false): Field =>
  ({key,label,type:'select',options:options.split('|'),value,required});
export const today = () => new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Kolkata',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
export function daysAgo(days: number): string {
  const d = new Date(today()+'T12:00:00+05:30'); d.setTime(d.getTime()-days*86400000);
  return new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Kolkata',year:'numeric',month:'2-digit',day:'2-digit'}).format(d);
}
const date = () => [field('date','Date','date',true,today())];
const range = () => [field('startDate','Start date','date',true,daysAgo(29)),field('endDate','End date','date',true,today())];
export const statuses = 'OPEN|IN_PROGRESS|WAITING_FOR_CUSTOMER|RESOLVED|CLOSED|REOPENED';
export const panels: Record<string,Panel[]> = {
  Overview: [
    {title:'Daily orders',path:'/dashboard/daily-orders',filters:date()},
    {title:'Total revenue',path:'/dashboard/total-revenue',filters:range()},
    {title:'Table occupancy',path:'/dashboard/table-occupancy',filters:date()},
    {title:'Customer count',path:'/dashboard/customer-count'},
    {title:'Pending orders',path:'/dashboard/pending-orders'},
    {title:'Average rating',path:'/dashboard/average-rating'}
  ],
  'Sales analytics': [
    {title:'Revenue trends',path:'/analytics/revenue-trends',filters:[select('period','Period','DAILY|MONTHLY','DAILY'),field('limit','Points','number',true,7,1,30)],chart:'trends'},
    {title:'Top-selling items',path:'/analytics/top-selling-items',filters:[field('limit','Limit','number',true,10,1,50)],chart:'topSellingItems'},
    {title:'Peak hours',path:'/analytics/peak-hours',filters:date(),chart:'hourlyDistribution'},
    {title:'Revenue comparison',path:'/analytics/revenue-comparison',filters:[select('timeframe','Timeframe','DAILY|WEEKLY|MONTHLY','DAILY')]}
  ],
  'Staff & shifts': [{title:'Attendance and shift roster',path:'/staff/attendance-shifts',filters:date(),table:'shiftRoster',formTitle:'Record staff attendance',form:[
    field('staffName','Staff name','text',true),field('staffRole','Staff role','text',true),field('shiftDate','Shift date','date',true,today()),
    select('shiftType','Shift','MORNING|AFTERNOON|EVENING|NIGHT|FULL_DAY','MORNING',true),
    field('checkInTime','Check-in','time'),field('checkOutTime','Check-out','time'),
    select('status','Attendance','PRESENT|LATE|HALF_DAY|ABSENT|ON_LEAVE','PRESENT',true),field('notes','Notes','textarea')]}],
  Inventory: [{title:'Low-stock alerts',path:'/inventory/alerts',table:'lowStockAlerts',formTitle:'Add or update stock item',form:[
    field('itemName','Item name','text',true),field('category','Category','text',true),field('currentQuantity','Current quantity','number',true,'',0),
    field('reorderLevel','Reorder level','number',true,'',0),field('unit','Unit','text',true),field('supplierName','Supplier')]}],
  Finance: [
    {title:'Expense tracker',path:'/expenses',filters:range(),table:'expenses',formTitle:'Record expense',form:[
      field('title','Expense title','text',true),select('category','Category','RAW_INGREDIENTS|PACKAGING|UTILITIES|STAFF_WAGES|MAINTENANCE|DELIVERY_FUEL|MARKETING|RENT|MISCELLANEOUS','RAW_INGREDIENTS',true),field('amount','Amount (₹)','number',true,'',0.01),field('expenseDate','Expense date','date',true,today()),select('paymentMode','Payment mode','CASH|UPI|BANK_TRANSFER|CARD','CASH'),field('notes','Notes','textarea')]},
    {title:'Profit and loss',path:'/analytics/profit-loss',filters:range()}
  ],
  Customers: [
    {title:'Customer feedback',path:'/customers/feedback',filters:[select('maxRating','Maximum stars','1|2|3|4|5'),field('limit','Limit','number',true,20,1,100)],table:'feedbackFeed'},
    {title:'Customer support tickets',path:'/support/tickets',filters:[select('status','Status',statuses)],table:'tickets',formTitle:'Create support ticket',form:[
      field('customerName','Customer name','text',true),field('customerEmail','Email','email',true),field('customerPhone','Phone','tel'),field('referenceOrderId','Reference order ID','number',false,'',1),field('subject','Subject','text',true),field('description','Description','textarea',true),select('priority','Priority','LOW|MEDIUM|HIGH|URGENT','MEDIUM'),field('assignedTo','Assigned to')]}
  ],
  Operations: [
    {title:'Delivery performance',path:'/analytics/delivery-performance'},
    {title:'Kitchen efficiency',path:'/analytics/kitchen-efficiency'}
  ],
  Reports: [{title:'Export managerial report',path:'/dashboard/total-revenue',filters:range()}]
};

// Dashboard sections use the same manager endpoints. Menu and public settings
// are deliberately read-only because mutations are restricted to ADMIN.
const previous = { ...panels };
const daily = previous['Overview'][0];
const revenue = { ...previous['Overview'][1], filters: [
  field('startDate','Start date','date',true,today()),
  field('endDate','End date','date',true,today())
]};
const occupancy = previous['Overview'][2];
const staff = previous['Staff & shifts'][0];
const delivery = previous['Operations'][0];
const trend = previous['Sales analytics'][0];
const top = previous['Sales analytics'][1];

export const dashboardPanels: Record<string, Panel[]> = {
  Dashboard: [daily, revenue, occupancy, { ...staff, form: undefined }, delivery,
    previous['Overview'][5], trend, {...top, filters:[field('limit','Limit','number',true,3,1,50)]}],
  Orders: [daily, previous['Overview'][4], previous['Operations'][1], delivery],
  Reservations: [occupancy],
  'Menu Management': [{title:'Menu catalog (read-only)',path:'/menu',apiPath:'/menu',table:'items'}, top],
  Inventory: previous['Inventory'],
  'Staff Management': previous['Staff & shifts'],
  'Reports & Analytics': [...previous['Sales analytics'], ...previous['Finance'], {...previous['Reports'][0],exportReport:true}],
  'Customers & Support': [previous['Overview'][3],previous['Overview'][5],...previous['Customers']],
  Settings: [{title:'Public restaurant settings (read-only)',path:'/settings/public',apiPath:'/settings/public'}]
};
export const navIcons: Record<string,string> = {
  Dashboard:'M3 10l9-7 9 7v11h-6v-7H9v7H3z',
  Orders:'M3 4h2l3 12h10l3-9H6M9 21h.01M18 21h.01',
  Reservations:'M3 5h18v16H3zM7 2v6M17 2v6M3 10h18',
  'Menu Management':'M4 3v7q0 3 3 3t3-3V3M7 3v18M16 3q-3 4-3 9h5v9M18 3v9',
  Inventory:'M3 7l9-5 9 5-9 5-9-5v10l9 5 9-5V7M12 12v10',
  'Staff Management':'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M17 4a4 4 0 0 1 0 7M22 21v-2a4 4 0 0 0-3-4',
  'Reports & Analytics':'M3 3v18h19M7 16v-6M12 16V6M17 16v-9',
  'Customers & Support':'M3 12a9 9 0 0 1 18 0v5h-4v-6h4M3 11h4v6H3zM17 17v2q0 2-5 2',
  Settings:'M12 2v4m0 12v4M2 12h4m12 0h4M5 5l3 3m8 8 3 3M5 19l3-3m8-8 3-3M12 6a6 6 0 1 0 0 12 6 6 0 0 0 0-12z'
};
