import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CatalogoApi } from './catalogo-api';

describe('CatalogoApi', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  });

  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('envía los filtros y la paginación al backend', () => {
    const api = TestBed.inject(CatalogoApi);
    api.buscar('Pérez', 'Novela', true, 1).subscribe();
    const peticion = TestBed.inject(HttpTestingController).expectOne(
      (solicitud) => solicitud.url === '/api/libros'
        && solicitud.params.get('buscar') === 'Pérez'
        && solicitud.params.get('genero') === 'Novela'
        && solicitud.params.get('soloDisponibles') === 'true'
        && solicitud.params.get('pagina') === '1'
        && solicitud.params.get('tamano') === '12',
    );
    peticion.flush({ libros: [], pagina: 1, tamano: 12, total: 0 });
  });
});
