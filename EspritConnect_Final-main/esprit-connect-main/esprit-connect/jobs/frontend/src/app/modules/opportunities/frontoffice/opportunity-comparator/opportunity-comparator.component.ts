import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { forkJoin } from 'rxjs';
import { ComparisonService } from '../../services/comparison.service';
import { OpportunityService, MatchScoreDTO } from '../../services/opportunity.service';
import { OpportunityDetailDTO } from '../../models/opportunity.model';
import { AuthService } from '../../../../core/auth/auth.service';

interface CompareRow {
  opp: OpportunityDetailDTO;
  match: MatchScoreDTO | null;
}

@Component({
  selector: 'app-opportunity-comparator',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './opportunity-comparator.component.html',
  styleUrl: './opportunity-comparator.component.scss'
})
export class OpportunityComparatorComponent implements OnInit {
  readonly comparison = inject(ComparisonService);
  private readonly oppService = inject(OpportunityService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  rows = signal<CompareRow[]>([]);
  loading = signal(false);

  ngOnInit(): void { this.load(); }

  load(): void {
    const ids = this.comparison.ids();
    if (ids.length === 0) {
      this.rows.set([]);
      return;
    }
    this.loading.set(true);
    const showMatch = this.auth.hasRole('STUDENT', 'ALUMNI');

    forkJoin(
      ids.map(id => this.oppService.getById(id))
    ).subscribe({
      next: opps => {
        // Charger les matches en parallele si applicable
        if (showMatch) {
          forkJoin(
            ids.map(id => this.oppService.getMatchScore(id))
          ).subscribe({
            next: matches => {
              this.rows.set(opps.map((opp, i) => ({ opp, match: matches[i] })));
              this.loading.set(false);
            },
            error: () => {
              this.rows.set(opps.map(opp => ({ opp, match: null })));
              this.loading.set(false);
            }
          });
        } else {
          this.rows.set(opps.map(opp => ({ opp, match: null })));
          this.loading.set(false);
        }
      },
      error: () => this.loading.set(false)
    });
  }

  removeFromCompare(oppId: number): void {
    this.comparison.remove(oppId);
    this.rows.update(arr => arr.filter(r => r.opp.id !== oppId));
  }

  clearAll(): void {
    if (!confirm('Vider la comparaison ?')) return;
    this.comparison.clear();
    this.rows.set([]);
  }

  matchClass(score: number | undefined): string {
    if (!score) return '';
    if (score >= 80) return 'match-high';
    if (score >= 50) return 'match-mid';
    return 'match-low';
  }
}
