import { Routes } from '@angular/router';
import { guard } from './auth';
import { LoginPage } from './login';
import { CustomersPage } from './customers';
import { InventoryPage } from './inventory';
import { OrdersPage } from './orders';
import { AnalyticsPage } from './analytics';
export const routes: Routes=[
  {path:'login',component:LoginPage},
  {path:'customers',component:CustomersPage,canActivate:[guard]},
  {path:'inventory',component:InventoryPage,canActivate:[guard]},
  {path:'orders',component:OrdersPage,canActivate:[guard]},
  {path:'analytics',component:AnalyticsPage,canActivate:[guard]},
  {path:'',pathMatch:'full',redirectTo:'customers'}, {path:'**',redirectTo:'customers'}
];
