import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface DatosLibro { titulo: string; autor: string; genero: string; sinopsis: string }
interface TokenCsrf { token: string; encabezado: string }

@Injectable({ providedIn: 'root' })
export class GestionApi {
  private readonly http = inject(HttpClient);
  async guardar(datos: DatosLibro, id?: number): Promise<void> {
    const csrf = await firstValueFrom(this.http.get<TokenCsrf>('/api/csrf'));
    const headers = new HttpHeaders().set(csrf.encabezado, csrf.token);
    if (id === undefined) await firstValueFrom(this.http.post('/api/gestion/libros', datos, { headers }));
    else await firstValueFrom(this.http.put(`/api/gestion/libros/${id}`, datos, { headers }));
  }
}
