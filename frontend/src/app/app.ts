import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);
  protected readonly status = signal<'checking' | 'ready' | 'unavailable'>('checking');

  constructor() {
    this.http.get<{ status: string }>('/api/health', { timeout: 5000 }).subscribe({
      next: (health) => this.status.set(health.status === 'UP' ? 'ready' : 'unavailable'),
      error: () => this.status.set('unavailable'),
    });
  }
}
