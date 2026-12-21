import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

interface SesionActual { nombre: string; correo: string; rol: string }
interface TokenCsrf { token: string; encabezado: string }

@Injectable({ providedIn: 'root' })
export class Sesion {
  private readonly http = inject(HttpClient);
  readonly actual = signal<SesionActual | null>(null);
  async consultar(): Promise<void> {
    try { this.actual.set(await firstValueFrom(this.http.get<SesionActual>('/api/sesion'))); }
    catch { this.actual.set(null); }
  }
  private async encabezados(): Promise<HttpHeaders> {
    const csrf = await firstValueFrom(this.http.get<TokenCsrf>('/api/csrf'));
    return new HttpHeaders().set(csrf.encabezado, csrf.token);
  }
  async ingresar(correo: string, contrasena: string): Promise<void> {
    const headers = await this.encabezados();
    const cuerpo = new URLSearchParams({ correo, contrasena }).toString();
    await firstValueFrom(this.http.post('/api/sesion', cuerpo, {
      headers: headers.set('Content-Type', 'application/x-www-form-urlencoded'), responseType: 'text',
    }));
    this.actual.set(await firstValueFrom(this.http.get<SesionActual>('/api/sesion')));
  }
  async registrar(nombre: string, correo: string, contrasena: string): Promise<void> {
    const headers = await this.encabezados();
    await firstValueFrom(this.http.post('/api/registro', { nombre, correo, contrasena }, { headers, responseType: 'text' }));
  }
  async salir(): Promise<void> {
    const headers = await this.encabezados();
    await firstValueFrom(this.http.post('/api/sesion/cerrar', '', { headers, responseType: 'text' }));
    this.actual.set(null);
  }
}
