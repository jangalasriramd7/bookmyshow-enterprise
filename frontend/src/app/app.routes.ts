import { Routes } from '@angular/router';
import { customerGuard, adminGuard } from './core/auth.guard';
import { AdminComponent } from './features/admin/admin.component';
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'movies' },
  { path: 'movies', loadComponent: () => import('./features/movies/movies.component').then(m => m.MoviesComponent) },
  { path: 'admin', component: AdminComponent, canActivate: [customerGuard, adminGuard] },
  { path: '**', redirectTo: 'movies' }
];
