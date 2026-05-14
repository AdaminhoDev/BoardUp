import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: '/dashboard', pathMatch: 'full' },
  { path: 'login',    loadComponent: () => import('./auth/login/login').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('./auth/register/register').then(m => m.RegisterComponent) },
  { path: 'dashboard', loadComponent: () => import('./dashboard/dashboard').then(m => m.Dashboard), canActivate: [authGuard] },
  { path: 'projects/:projectId', loadComponent: () => import('./project-detail/project-detail').then(m => m.ProjectDetail), canActivate: [authGuard] },
  { path: 'projects/:projectId/boards/:boardId', loadComponent: () => import('./board/board').then(m => m.Board), canActivate: [authGuard] },
  { path: '**', redirectTo: '/login' },
];
