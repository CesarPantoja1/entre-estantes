import { signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Subject, of } from 'rxjs';
import { vi } from 'vitest';
import { Sesion } from '../../core/sesion';
import { CatalogoApi, PaginaLibros } from '../catalogo/catalogo-api';
import { GestionApi } from './gestion-api';
import { Gestion } from './gestion';

describe('Gestión del catálogo', () => {
  const libro = (titulo: string) => ({ id: 1, titulo, autor: 'Autora', genero: 'Novela', sinopsis: '', ejemplaresDisponibles: 1 });
  const pagina = (titulo: string): PaginaLibros => ({ libros: [libro(titulo)], pagina: 0, tamano: 12, total: 1 });

  it('no muestra las acciones de gestión a un lector', async () => {
    const sesion = { actual: signal({ nombre: 'Ana', correo: 'ana@example.invalid', rol: 'LECTOR' }), consultar: async () => {} };
    const buscar = vi.fn();
    TestBed.configureTestingModule({ providers: [
      { provide: Sesion, useValue: sesion }, { provide: CatalogoApi, useValue: { buscar } },
      { provide: GestionApi, useValue: {} },
    ] });
    const fixture = TestBed.createComponent(Gestion);
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Esta sección está disponible para gerentes');
    expect(buscar).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('button')).toBeNull();
  });

  it('conserva la búsqueda más reciente aunque otra respuesta llegue tarde', async () => {
    const sesion = { actual: signal({ nombre: 'Gerente', correo: 'gerente@example.invalid', rol: 'GERENTE' }), consultar: async () => {} };
    const antigua = new Subject<PaginaLibros>();
    const nueva = new Subject<PaginaLibros>();
    const buscar = vi.fn().mockReturnValueOnce(of(pagina('Inicial'))).mockReturnValueOnce(antigua).mockReturnValueOnce(nueva);
    TestBed.configureTestingModule({ providers: [
      { provide: Sesion, useValue: sesion }, { provide: CatalogoApi, useValue: { buscar } },
      { provide: GestionApi, useValue: {} },
    ] });
    const fixture = TestBed.createComponent(Gestion);
    await fixture.whenStable();
    const input = fixture.nativeElement.querySelector('#buscar-gestion') as HTMLInputElement;
    const formulario = input.closest('form')!;
    input.value = 'antigua'; input.dispatchEvent(new Event('input')); formulario.dispatchEvent(new Event('submit'));
    input.value = 'nueva'; input.dispatchEvent(new Event('input')); formulario.dispatchEvent(new Event('submit'));
    nueva.next(pagina('Resultado nuevo')); nueva.complete();
    await fixture.whenStable();
    antigua.next(pagina('Resultado antiguo')); antigua.complete();
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Resultado nuevo');
    expect(fixture.nativeElement.textContent).not.toContain('Resultado antiguo');
  });

  it('valida el título y comunica un rechazo de permisos al guardar', async () => {
    const sesion = { actual: signal({ nombre: 'Gerente', correo: 'gerente@example.invalid', rol: 'GERENTE' }), consultar: async () => {} };
    const guardar = vi.fn().mockRejectedValue(new HttpErrorResponse({ status: 403 }));
    TestBed.configureTestingModule({ providers: [
      { provide: Sesion, useValue: sesion }, { provide: CatalogoApi, useValue: { buscar: () => of(pagina('Inicial')) } },
      { provide: GestionApi, useValue: { guardar } },
    ] });
    const fixture = TestBed.createComponent(Gestion);
    await fixture.whenStable();
    const botones = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    botones.find((boton) => boton.textContent?.includes('Nuevo título'))!.click();
    await fixture.whenStable();
    const formulario = fixture.nativeElement.querySelector('.formulario form') as HTMLFormElement;
    formulario.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('título, autor y género son obligatorios');
    expect(guardar).not.toHaveBeenCalled();
    const campos = formulario.querySelectorAll('input');
    for (const [indice, valor] of ['Título', 'Autora', 'Novela'].entries()) {
      campos[indice].value = valor;
      campos[indice].dispatchEvent(new Event('input', { bubbles: true }));
    }
    formulario.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
    expect(guardar).toHaveBeenCalledOnce();
    expect(fixture.nativeElement.textContent).toContain('Tu sesión no tiene permiso');
    expect(fixture.nativeElement.querySelector('.formulario')).not.toBeNull();
  });
});
