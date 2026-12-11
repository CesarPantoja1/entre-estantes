import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface Libro {
  id: number;
  titulo: string;
  autor: string;
  genero: string;
  sinopsis: string;
  ejemplaresDisponibles: number;
}

export interface PaginaLibros {
  libros: Libro[];
  pagina: number;
  tamano: number;
  total: number;
}

@Injectable({ providedIn: 'root' })
export class CatalogoApi {
  private readonly http = inject(HttpClient);

  buscar(buscar: string, genero: string, soloDisponibles: boolean, pagina: number) {
    const params = new HttpParams()
      .set('buscar', buscar)
      .set('genero', genero)
      .set('soloDisponibles', soloDisponibles)
      .set('pagina', pagina)
      .set('tamano', 12);
    return this.http.get<PaginaLibros>('/api/libros', { params, timeout: 5000 });
  }

  obtener(id: string) {
    return this.http.get<Libro>(`/api/libros/${encodeURIComponent(id)}`, { timeout: 5000 });
  }
}
