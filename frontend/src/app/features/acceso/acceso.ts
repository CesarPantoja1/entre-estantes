import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormField, form } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { Sesion } from '../../core/sesion';

@Component({
  imports: [FormField],
  selector: 'app-acceso',
  styleUrl: './acceso.css',
  templateUrl: './acceso.html',
})
export class Acceso {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);
  protected readonly registro = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly mensaje = signal('');
  protected readonly datos = signal({ nombre: '', correo: '', contrasena: '' });
  protected readonly campos = form(this.datos);

  protected cambiarModo(): void {
    this.registro.update((valor) => !valor);
    this.mensaje.set('');
  }

  protected async enviar(evento: Event): Promise<void> {
    evento.preventDefault();
    if (this.ocupado()) return;
    const { nombre, correo, contrasena } = this.datos();
    if (!correo.trim() || !contrasena || (this.registro() && (!nombre.trim() || contrasena.length < 10))) {
      this.mensaje.set('Revisa tus datos. La contraseña debe tener al menos 10 caracteres al crear una cuenta.');
      return;
    }
    this.ocupado.set(true);
    this.mensaje.set('');
    try {
      if (this.registro()) await this.sesion.registrar(nombre, correo, contrasena);
      await this.sesion.ingresar(correo, contrasena);
      await this.router.navigateByUrl('/catalogo');
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 409) this.mensaje.set('No pudimos crear la cuenta. Revisa el correo o inicia sesión.');
      else if (error instanceof HttpErrorResponse && error.status === 401) this.mensaje.set('Correo o contraseña incorrectos.');
      else if (error instanceof HttpErrorResponse && error.status === 400) this.mensaje.set('Revisa el correo y la contraseña e inténtalo de nuevo.');
      else this.mensaje.set('No pudimos completar la solicitud. Inténtalo de nuevo.');
    } finally { this.ocupado.set(false); }
  }
}
