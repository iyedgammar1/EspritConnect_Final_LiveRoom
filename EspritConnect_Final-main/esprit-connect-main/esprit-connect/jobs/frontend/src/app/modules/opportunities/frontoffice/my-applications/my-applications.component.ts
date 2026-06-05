import { Component, inject, signal, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApplicationService, ApplicationDTO, Page } from '../../services/application.service';

@Component({
  selector: 'app-my-applications',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './my-applications.component.html',
  styleUrl: './my-applications.component.scss'
})
export class MyApplicationsComponent implements OnInit {
  private readonly service = inject(ApplicationService);

  page = signal<Page<ApplicationDTO> | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.myApplications(0, 20).subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: e => { this.error.set('Impossible de charger les candidatures.'); this.loading.set(false); console.error(e); }
    });
  }

  statusClass(status: string): string {
    return 'status-' + status.toLowerCase();
  }

  /** Préfixe /api si l'URL stockée ne l'a pas (compat. CV uploadés avant le fix). */
  cvHref(url: string): string {
    if (!url) return '';
    return url.startsWith('/api/') ? url : url.replace(/^\/?files\//, '/api/files/');
  }

  /** Retourne un texte humain : "il y a 2h", "il y a 3 jours". */
  elapsedSince(iso: string): string {
    const past = new Date(iso).getTime();
    const now = Date.now();
    const ms = now - past;
    if (ms < 60_000) return 'il y a moins d\'une minute';
    const minutes = Math.floor(ms / 60_000);
    if (minutes < 60) return `il y a ${minutes} min`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `il y a ${hours} h`;
    const days = Math.floor(hours / 24);
    if (days < 30) return `il y a ${days} jour${days > 1 ? 's' : ''}`;
    const months = Math.floor(days / 30);
    return `il y a ${months} mois`;
  }
}
