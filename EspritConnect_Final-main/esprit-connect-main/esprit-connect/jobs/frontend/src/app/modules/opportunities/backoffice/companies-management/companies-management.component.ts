import { Component, inject, signal, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CompanyService, Page } from '../../services/company.service';
import { CompanyDTO } from '../../models/opportunity.model';
import { AuthService } from '../../../../core/auth/auth.service';

@Component({
  selector: 'app-companies-management',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './companies-management.component.html',
  styleUrl: './companies-management.component.scss'
})
export class CompaniesManagementComponent implements OnInit {
  private readonly service = inject(CompanyService);
  readonly auth = inject(AuthService);

  page = signal<Page<CompanyDTO> | null>(null);
  loading = signal(false);
  filter = signal<'all' | 'verified' | 'pending'>('all');

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    const v = this.filter() === 'verified' ? true : this.filter() === 'pending' ? false : undefined;
    this.service.list(v).subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  setFilter(f: 'all' | 'verified' | 'pending'): void {
    this.filter.set(f);
    this.load();
  }

  verify(company: CompanyDTO): void {
    if (company.verified) return;
    this.service.verify(company.id).subscribe({
      next: updated => this.page.update(p => {
        if (!p) return p;
        return { ...p, content: p.content.map(c => c.id === updated.id ? updated : c) };
      }),
      error: (e: any) => alert(e?.error?.message ?? 'Erreur')
    });
  }

  remove(company: CompanyDTO): void {
    if (!confirm(`Supprimer "${company.name}" et toutes ses offres associées ?`)) return;
    this.service.delete(company.id).subscribe({
      next: () => this.load(),
      error: (e: any) => alert(e?.error?.message ?? 'Erreur')
    });
  }

  // Le casting Date pour le DatePipe (pas de createdAt dans CompanyDTO actuellement)
  // c'est pour eviter une erreur si on l'ajoute plus tard
  asDate(s: any): Date | null { return s ? new Date(s) : null; }
}
