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
      await Promise.resolve(); await Promise.resolve();
      const peticion = http.expectOne(id === undefined ? '/api/gestion/libros' : '/api/gestion/libros/42');
      expect(peticion.request.method).toBe(id === undefined ? 'POST' : 'PUT');
      expect(peticion.request.headers.get('X-CSRF-TOKEN')).toBe('token');
      expect(peticion.request.body).toEqual(datos);
      peticion.flush({ id: id ?? 1 });
      await resultado;
    }
  });

  it('lista ejemplares y protege el registro, retiro y foto con CSRF', async () => {
    const api = TestBed.inject(GestionApi);
    const http = TestBed.inject(HttpTestingController);
    const lista = api.listarEjemplares(4, 1);
    const consulta = http.expectOne((request) => request.url === '/api/gestion/libros/4/ejemplares' && request.params.get('pagina') === '1');
    consulta.flush({ ejemplares: [], pagina: 1, tamano: 20, total: 0 });
    expect((await lista).total).toBe(0);

    const operaciones = [
      { ejecutar: () => api.registrarEjemplar(4, 'BIB-001'), url: '/api/gestion/libros/4/ejemplares', metodo: 'POST' },
      { ejecutar: () => api.retirarEjemplar(8), url: '/api/gestion/ejemplares/8/retiro', metodo: 'POST' },
      { ejecutar: () => api.subirFoto(8, new File(['foto'], 'foto.png', { type: 'image/png' })), url: '/api/gestion/ejemplares/8/foto', metodo: 'PUT' },
    ];
    for (const operacion of operaciones) {
      const resultado = operacion.ejecutar();
      http.expectOne('/api/csrf').flush({ token: 'token', encabezado: 'X-CSRF-TOKEN' });
      await Promise.resolve(); await Promise.resolve();
      const peticion = http.expectOne(operacion.url);
      expect(peticion.request.method).toBe(operacion.metodo);
      expect(peticion.request.headers.get('X-CSRF-TOKEN')).toBe('token');
      if (operacion.metodo === 'PUT') expect(peticion.request.body instanceof FormData).toBe(true);
      peticion.flush(operacion.metodo === 'PUT' ? '' : {});
      await resultado;
    }
  });
});
