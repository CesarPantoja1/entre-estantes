import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Sesion } from './sesion';

describe('Sesion', () => {
  beforeEach(() => TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }));
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('obtiene CSRF, inicia sesión y consulta la identidad', async () => {
    const sesion = TestBed.inject(Sesion);
    const http = TestBed.inject(HttpTestingController);
    const resultado = sesion.ingresar('lector@ejemplo.com', 'clave de prueba');
    http.expectOne('/api/csrf').flush({ token: 'token-prueba', encabezado: 'X-CSRF-TOKEN' });
    await Promise.resolve();
    await Promise.resolve();
    const entrada = http.expectOne('/api/sesion');
    expect(entrada.request.method).toBe('POST');
    expect(entrada.request.headers.get('X-CSRF-TOKEN')).toBe('token-prueba');
    expect(entrada.request.body).toContain('correo=lector%40ejemplo.com');
    entrada.flush('', { status: 204, statusText: 'No Content' });
    await Promise.resolve();
    http.expectOne('/api/sesion').flush({ nombre: 'Lector', correo: 'lector@ejemplo.com', rol: 'LECTOR' });
    await resultado;
    expect(sesion.actual()?.rol).toBe('LECTOR');
  });
});
