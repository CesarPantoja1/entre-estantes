import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Sesion } from './core/sesion';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly sesion = inject(Sesion);
  protected readonly errorSesion = signal('');
  constructor() { void this.sesion.consultar(); }
  protected async salir(): Promise<void> {
    try { await this.sesion.salir(); this.errorSesion.set(''); }
    catch { this.errorSesion.set('No se pudo cerrar la sesión. Inténtalo de nuevo.'); }
  }
}
