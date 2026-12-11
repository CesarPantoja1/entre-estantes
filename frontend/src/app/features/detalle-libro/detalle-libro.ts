import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, map, of, switchMap } from 'rxjs';
import { CatalogoApi, Libro } from '../catalogo/catalogo-api';

@Component({
  selector: 'app-detalle-libro',
  imports: [RouterLink],
  templateUrl: './detalle-libro.html',
  styleUrl: './detalle-libro.css',
})
export class DetalleLibro {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(CatalogoApi);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly libro = signal<Libro | null>(null);
  protected readonly estado = signal<'cargando' | 'listo' | 'error' | 'no-encontrado'>('cargando');

  constructor() {
    this.route.paramMap.pipe(
      switchMap((params) => {
        const id = params.get('id') ?? '';
        if (!/^[1-9]\d*$/.test(id)) return of({ libro: null, estado: 'no-encontrado' as const });
        this.estado.set('cargando');
        return this.api.obtener(id).pipe(
          map((libro) => ({ libro, estado: 'listo' as const })),
          catchError((error: { status?: number }) => of({
            libro: null, estado: error.status === 404 ? 'no-encontrado' as const : 'error' as const,
          })),
        );
      }),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe((resultado) => {
      this.libro.set(resultado.libro);
      this.estado.set(resultado.estado);
    });
  }
}
