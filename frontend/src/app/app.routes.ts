import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'catalogo' },
  { path: 'acceso', loadComponent: () => import('./features/acceso/acceso').then((module) => module.Acceso) },
  { path: 'gestion', loadComponent: () => import('./features/gestion/gestion').then((module) => module.Gestion) },
  {
    path: 'catalogo',
    loadComponent: () => import('./features/catalogo/catalogo').then((module) => module.Catalogo),
  },
  {
    path: 'libros/:id',
    loadComponent: () => import('./features/detalle-libro/detalle-libro').then((module) => module.DetalleLibro),
  },
  { path: '**', redirectTo: 'catalogo' },
];
