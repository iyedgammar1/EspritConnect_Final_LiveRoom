import { Component, inject, signal, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { OpportunityService } from '../../services/opportunity.service';
import { OpportunityListDTO, OpportunitySearchCriteria, Page } from '../../models/opportunity.model';
import { OpportunityCardComponent } from '../../shared/opportunity-card/opportunity-card.component';
import { OpportunityFiltersComponent } from '../../shared/opportunity-filters/opportunity-filters.component';
import { ComparisonService } from '../../services/comparison.service';

@Component({
  selector: 'app-opportunities-list',
  standalone: true,
  imports: [FormsModule, RouterLink, OpportunityCardComponent, OpportunityFiltersComponent],
  templateUrl: './opportunities-list.component.html',
  styleUrl: './opportunities-list.component.scss'
})
export class OpportunitiesListComponent implements OnInit {
  private readonly service = inject(OpportunityService);
  readonly comparison = inject(ComparisonService);

  page = signal<Page<OpportunityListDTO> | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);
  searchText = signal('');
  private currentCriteria: OpportunitySearchCriteria = {};

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.list(0, 20).subscribe({
      next: (p) => { this.page.set(p); this.loading.set(false); },
      error: (e) => {
        this.error.set('Impossible de charger les offres. Le backend est-il démarré sur le port 8089 ?');
        this.loading.set(false);
        console.error(e);
      }
    });
  }

  onFilterChange(criteria: OpportunitySearchCriteria): void {
    this.currentCriteria = criteria;
    this.applySearch();
  }

  onSearchTextChange(): void {
    this.currentCriteria = { ...this.currentCriteria, keyword: this.searchText() || undefined };
    this.applySearch();
  }

  private applySearch(): void {
    const hasFilter = Object.values(this.currentCriteria).some(v => v !== undefined && v !== null && v !== '');
    if (!hasFilter) { this.loadAll(); return; }

    this.loading.set(true);
    this.error.set(null);
    this.service.search(this.currentCriteria, 0, 20).subscribe({
      next: (p) => { this.page.set(p); this.loading.set(false); },
      error: (e) => {
        this.error.set('Erreur lors de la recherche');
        this.loading.set(false);
        console.error(e);
      }
    });
  }
}
