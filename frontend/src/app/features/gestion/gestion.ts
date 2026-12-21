import { HttpErrorResponse } from '@angular/common/http';
import { DOCUMENT } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormField, form } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Sesion } from '../../core/sesion';
import { CatalogoApi, Libro, PaginaLibros } from '../catalogo/catalogo-api';
import { Ejemplar, GestionApi, PaginaEjemplares } from './gestion-api';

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
  private readonly documento = inject(DOCUMENT);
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
  protected readonly seleccionado = signal<Libro | null>(null);
  protected readonly copias = signal<PaginaEjemplares | null>(null);
  protected readonly cargandoCopias = signal(false);
  protected readonly operandoCopia = signal(false);
  protected readonly errorCopia = signal('');
  protected readonly avisoCopia = signal('');
  protected readonly confirmacionRetiro = signal<number | null>(null);
  protected readonly codigo = signal({ valor: '' });
  protected readonly campoCodigo = form(this.codigo);
  protected readonly revisionFoto = signal(0);
  private secuenciaCopias = 0;
  private secuenciaTitulos = 0;

  constructor() { void this.iniciar(); }
  private async iniciar(): Promise<void> {
    await this.sesion.consultar();
    this.comprobando.set(false);
    if (this.sesion.actual()?.rol === 'GERENTE') await this.cargar(0);
  }
  protected async cargar(pagina: number): Promise<void> {
    const secuencia = ++this.secuenciaTitulos;
    this.cargando.set(true); this.error.set('');
    try {
      const resultado = await firstValueFrom(this.catalogo.buscar(this.busqueda(), '', false, pagina));
      if (secuencia === this.secuenciaTitulos) this.resultado.set(resultado);
    } catch {
      if (secuencia === this.secuenciaTitulos) this.error.set('No pudimos cargar los títulos. Inténtalo de nuevo.');
    } finally { if (secuencia === this.secuenciaTitulos) this.cargando.set(false); }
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
  protected async abrirCopias(libro: Libro): Promise<void> {
    this.seleccionado.set(libro); this.copias.set(null); this.errorCopia.set('');
    this.avisoCopia.set(''); this.confirmacionRetiro.set(null); this.codigo.set({ valor: '' });
    requestAnimationFrame(() => this.documento.getElementById('copias-titulo')?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    await this.cargarCopias(0);
  }
  protected cerrarCopias(): void { this.secuenciaCopias++; this.seleccionado.set(null); this.copias.set(null); }
  protected async cargarCopias(pagina: number): Promise<void> {
    const libro = this.seleccionado(); if (!libro) return;
    const secuencia = ++this.secuenciaCopias;
    this.cargandoCopias.set(true); this.errorCopia.set('');
    try {
      const resultado = await this.api.listarEjemplares(libro.id, pagina);
      if (secuencia === this.secuenciaCopias) this.copias.set(resultado);
    } catch {
      if (secuencia === this.secuenciaCopias) this.errorCopia.set('No pudimos cargar los ejemplares. Inténtalo de nuevo.');
    } finally { if (secuencia === this.secuenciaCopias) this.cargandoCopias.set(false); }
  }
  protected async registrarCopia(evento: Event): Promise<void> {
    evento.preventDefault();
    const libro = this.seleccionado(); const codigo = this.codigo().valor.trim();
    if (!libro || this.operandoCopia()) return;
    if (!codigo || codigo.length > 50) { this.errorCopia.set('Ingresa un código de entre 1 y 50 caracteres.'); return; }
    this.operandoCopia.set(true); this.errorCopia.set(''); this.avisoCopia.set('');
    try {
      await this.api.registrarEjemplar(libro.id, codigo); this.codigo.set({ valor: '' });
      this.avisoCopia.set('El ejemplar se registró correctamente.');
      await this.cargarCopias(0); await this.cargar(this.resultado()?.pagina ?? 0);
    } catch (error) {
      this.errorCopia.set(error instanceof HttpErrorResponse && error.status === 409
        ? 'Ya existe un ejemplar con ese código.' : 'No pudimos registrar el ejemplar.');
    } finally { this.operandoCopia.set(false); }
  }
  protected async retirarCopia(ejemplar: Ejemplar): Promise<void> {
    if (this.operandoCopia()) return;
    this.operandoCopia.set(true); this.errorCopia.set(''); this.avisoCopia.set('');
    try {
      await this.api.retirarEjemplar(ejemplar.id); this.confirmacionRetiro.set(null);
      this.avisoCopia.set('El ejemplar se retiró y conserva su historial.');
      await this.cargarCopias(this.copias()?.pagina ?? 0); await this.cargar(this.resultado()?.pagina ?? 0);
    } catch (error) {
      this.errorCopia.set(error instanceof HttpErrorResponse && error.status === 409
        ? 'El ejemplar cambió de estado y no se puede retirar. Actualiza la lista.' : 'No pudimos retirar el ejemplar.');
    } finally { this.operandoCopia.set(false); }
  }
  protected async cambiarFoto(evento: Event, ejemplar: Ejemplar): Promise<void> {
    const input = evento.target as HTMLInputElement; const archivo = input.files?.[0]; input.value = '';
    if (!archivo || this.operandoCopia()) return;
    if (!['image/jpeg', 'image/png'].includes(archivo.type) || archivo.size > 2 * 1024 * 1024 || archivo.size === 0) {
      this.errorCopia.set('Selecciona una imagen JPEG o PNG de hasta 2 MB.'); return;
    }
    this.operandoCopia.set(true); this.errorCopia.set(''); this.avisoCopia.set('');
    try {
      await this.api.subirFoto(ejemplar.id, archivo); this.revisionFoto.update((valor) => valor + 1);
      this.avisoCopia.set('La foto se guardó correctamente.');
    } catch { this.errorCopia.set('No pudimos guardar la foto. Comprueba el formato y vuelve a intentarlo.'); }
    finally { this.operandoCopia.set(false); }
  }
  protected estadoCopia(estado: string): string {
    const etiquetas: Record<string, string> = { DISPONIBLE: 'Disponible', RESERVADO: 'Reservado', PRESTADO: 'Prestado', EN_MANTENIMIENTO: 'En mantenimiento', RETIRADO: 'Retirado' };
    return etiquetas[estado] ?? estado;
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
