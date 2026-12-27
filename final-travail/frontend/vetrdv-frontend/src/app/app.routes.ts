import { Routes } from '@angular/router';
import { AccountsPage } from './pages/accounts.page';
import { DataPage } from './pages/data.page';
import { SyncPage } from './pages/sync.page';
import { AsyncPage } from './pages/async.page';
import { SecurityPage } from './pages/security.page';
import { SupervisionPage } from './pages/supervision.page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'comptes' },
  { path: 'comptes', component: AccountsPage, title: 'VetRDV · Comptes' },
  { path: 'donnees', component: DataPage, title: 'VetRDV · Données' },
  { path: 'synchrone', component: SyncPage, title: 'VetRDV · Synchrone' },
  { path: 'asynchrone', component: AsyncPage, title: 'VetRDV · Asynchrone' },
  { path: 'securite', component: SecurityPage, title: 'VetRDV · Sécurité' },
  { path: 'supervision', component: SupervisionPage, title: 'VetRDV · Supervision' },
  { path: '**', redirectTo: 'comptes' },
];
