import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, debounceTime, of, Subject, switchMap, tap } from 'rxjs';
import { CatalogoApi, PaginaLibros } from './catalogo-api';

@Component({
  selector: 'app-catalogo',
  imports: [RouterLink],
  templateUrl: './catalogo.html',
  styleUrl: './catalogo.css',
})
export class Catalogo {
  private readonly api = inject(CatalogoApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly cambios = new Subject<void>();
  protected readonly generos = ['Todos', 'Novela', 'Fantasía', 'Poesía', 'Ensayo'];
  protected readonly resultado = signal<PaginaLibros | null>(null);
  protected readonly estado = signal<'cargando' | 'listo' | 'error'>('cargando');
  protected buscar = '';
  protected genero = 'Todos';
  protected soloDisponibles = false;
  protected pagina = 0;

  constructor() {
    this.cambios.pipe(
      tap(() => this.estado.set('cargando')),
      debounceTime(200),
      switchMap(() => this.api.buscar(this.buscar, this.genero === 'Todos' ? '' : this.genero, this.soloDisponibles, this.pagina)
        .pipe(catchError(() => of(null)))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe((pagina) => {
      this.resultado.set(pagina);
      this.estado.set(pagina ? 'listo' : 'error');
    });
    this.cambios.next();
  }

  protected filtrar() {
    this.pagina = 0;
    this.cambios.next();
  }

  protected seleccionarGenero(genero: string) {
    this.genero = genero;
    this.filtrar();
  }

  protected cambiarPagina(pagina: number) {
    this.pagina = pagina;
    this.cambios.next();
  }

  protected limpiar() {
    this.buscar = '';
    this.genero = 'Todos';
    this.soloDisponibles = false;
    this.filtrar();
  }

  protected reintentar() {
    this.cambios.next();
  }
}
