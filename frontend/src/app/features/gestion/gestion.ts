import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormField, form } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Sesion } from '../../core/sesion';
import { CatalogoApi, Libro, PaginaLibros } from '../catalogo/catalogo-api';
import { GestionApi } from './gestion-api';

@Component({
  imports: [FormField],
  selector: 'app-gestion',
  styleUrl: './gestion.css',
  templateUrl: './gestion.html',
})
export class Gestion {
  protected readonly sesion = inject(Sesion);
  private readonly catalogo = inject(CatalogoApi);
  private readonly api = inject(GestionApi);
  protected readonly comprobando = signal(true);
  protected readonly cargando = signal(false);
  protected readonly guardando = signal(false);
  protected readonly resultado = signal<PaginaLibros | null>(null);
  protected readonly error = signal('');
  protected readonly aviso = signal('');
  protected readonly editando = signal<number | null>(null);
  protected readonly formularioVisible = signal(false);
  protected readonly busqueda = signal('');
  protected readonly datos = signal({ titulo: '', autor: '', genero: '', sinopsis: '' });
  protected readonly campos = form(this.datos);

  constructor() { void this.iniciar(); }
  private async iniciar(): Promise<void> {
    await this.sesion.consultar();
    this.comprobando.set(false);
    if (this.sesion.actual()?.rol === 'GERENTE') await this.cargar(0);
  }
  protected async cargar(pagina: number): Promise<void> {
    this.cargando.set(true); this.error.set('');
    try { this.resultado.set(await firstValueFrom(this.catalogo.buscar(this.busqueda(), '', false, pagina))); }
    catch { this.error.set('No pudimos cargar los títulos. Inténtalo de nuevo.'); }
    finally { this.cargando.set(false); }
  }
  protected buscar(evento: Event): void { evento.preventDefault(); void this.cargar(0); }
  protected nuevo(): void {
    this.editando.set(null); this.datos.set({ titulo: '', autor: '', genero: '', sinopsis: '' });
    this.error.set(''); this.aviso.set(''); this.formularioVisible.set(true);
  }
  protected editar(libro: Libro): void {
    this.editando.set(libro.id);
    this.datos.set({ titulo: libro.titulo, autor: libro.autor, genero: libro.genero, sinopsis: libro.sinopsis });
    this.error.set(''); this.aviso.set(''); this.formularioVisible.set(true);
  }
  protected async guardar(evento: Event): Promise<void> {
    evento.preventDefault();
    if (this.guardando()) return;
    const datos = this.datos();
    if (!datos.titulo.trim() || !datos.autor.trim() || !datos.genero.trim() || datos.titulo.trim().length > 200 || datos.autor.trim().length > 200 || datos.genero.trim().length > 100 || datos.sinopsis.trim().length > 10000) {
      this.error.set('Revisa los campos: título, autor y género son obligatorios y deben respetar los límites indicados.'); return;
    }
    this.guardando.set(true); this.error.set('');
    try {
      await this.api.guardar(datos, this.editando() ?? undefined);
      this.formularioVisible.set(false);
      this.aviso.set(this.editando() === null ? 'El título se creó correctamente.' : 'Los cambios se guardaron correctamente.');
      await this.cargar(0);
    } catch (error) {
      this.error.set(error instanceof HttpErrorResponse && (error.status === 401 || error.status === 403)
        ? 'Tu sesión no tiene permiso para gestionar títulos. Inicia sesión nuevamente.'
        : 'No pudimos guardar el título. Revisa los datos e inténtalo de nuevo.');
    } finally { this.guardando.set(false); }
  }
}
