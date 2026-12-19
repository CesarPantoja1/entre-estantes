import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { GestionApi } from './gestion-api';

describe('GestionApi', () => {
  beforeEach(() => TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }));
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('usa un token CSRF y crea o edita según el identificador', async () => {
    const api = TestBed.inject(GestionApi);
    const http = TestBed.inject(HttpTestingController);
    const datos = { titulo: 'Libro', autor: 'Autora', genero: 'Novela', sinopsis: 'Texto' };
    for (const id of [undefined, 42]) {
      const resultado = api.guardar(datos, id);
      http.expectOne('/api/csrf').flush({ token: 'token', encabezado: 'X-CSRF-TOKEN' });
      await Promise.resolve();
      const peticion = http.expectOne(id === undefined ? '/api/gestion/libros' : '/api/gestion/libros/42');
      expect(peticion.request.method).toBe(id === undefined ? 'POST' : 'PUT');
      expect(peticion.request.headers.get('X-CSRF-TOKEN')).toBe('token');
      expect(peticion.request.body).toEqual(datos);
      peticion.flush({ id: id ?? 1 });
      await resultado;
    }
  });
});
