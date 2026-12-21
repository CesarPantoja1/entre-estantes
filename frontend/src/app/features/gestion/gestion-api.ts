import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface DatosLibro { titulo: string; autor: string; genero: string; sinopsis: string }
export interface Ejemplar { id: number; libroId: number; codigo: string; estado: string }
export interface PaginaEjemplares { ejemplares: Ejemplar[]; pagina: number; tamano: number; total: number }
interface TokenCsrf { token: string; encabezado: string }

@Injectable({ providedIn: 'root' })
export class GestionApi {
  private readonly http = inject(HttpClient);
  private async encabezados(): Promise<HttpHeaders> {
    const csrf = await firstValueFrom(this.http.get<TokenCsrf>('/api/csrf'));
    return new HttpHeaders().set(csrf.encabezado, csrf.token);
  }
  async guardar(datos: DatosLibro, id?: number): Promise<void> {
    const headers = await this.encabezados();
    if (id === undefined) await firstValueFrom(this.http.post('/api/gestion/libros', datos, { headers }));
    else await firstValueFrom(this.http.put(`/api/gestion/libros/${id}`, datos, { headers }));
  }
  listarEjemplares(libroId: number, pagina: number): Promise<PaginaEjemplares> {
    return firstValueFrom(this.http.get<PaginaEjemplares>(`/api/gestion/libros/${libroId}/ejemplares`, { params: { pagina, tamano: 20 } }));
  }
  async registrarEjemplar(libroId: number, codigo: string): Promise<void> {
    const headers = await this.encabezados();
    await firstValueFrom(this.http.post(`/api/gestion/libros/${libroId}/ejemplares`, { codigo }, { headers }));
  }
  async retirarEjemplar(id: number): Promise<void> {
    const headers = await this.encabezados();
    await firstValueFrom(this.http.post(`/api/gestion/ejemplares/${id}/retiro`, {}, { headers }));
  }
  async subirFoto(id: number, archivo: File): Promise<void> {
    const headers = await this.encabezados();
    const cuerpo = new FormData(); cuerpo.append('archivo', archivo);
    await firstValueFrom(this.http.put(`/api/gestion/ejemplares/${id}/foto`, cuerpo, { headers, responseType: 'text' }));
  }
}
