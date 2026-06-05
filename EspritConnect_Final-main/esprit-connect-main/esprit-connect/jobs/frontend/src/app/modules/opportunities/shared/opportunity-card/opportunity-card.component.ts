import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { OpportunityListDTO } from '../../models/opportunity.model';
import { MatchScoreDTO, OpportunityService } from '../../services/opportunity.service';
import { AuthService } from '../../../../core/auth/auth.service';
import { ComparisonService } from '../../services/comparison.service';

@Component({
  selector: 'app-opportunity-card',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './opportunity-card.component.html',
  styleUrl: './opportunity-card.component.scss'
})
export class OpportunityCardComponent implements OnInit {
  @Input({ required: true }) opportunity!: OpportunityListDTO;
  /** Active le badge match pour STUDENT/ALUMNI uniquement (les recruteurs en ont moins l'utilité). */
  @Input() showMatch = true;

  private readonly oppService = inject(OpportunityService);
  private readonly auth = inject(AuthService);
  readonly comparison = inject(ComparisonService);

  match = signal<MatchScoreDTO | null>(null);
  matchLoading = signal(false);

  ngOnInit(): void {
    if (this.showMatch && this.auth.hasRole('STUDENT', 'ALUMNI')) {
      this.matchLoading.set(true);
      this.oppService.getMatchScore(this.opportunity.id).subscribe({
        next: m => { this.match.set(m); this.matchLoading.set(false); },
        error: () => this.matchLoading.set(false)
      });
    }
  }

  get initials(): string {
    return this.opportunity.companyName
      .split(' ')
      .map(w => w[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();
  }

  matchClass(score: number): string {
    if (score >= 80) return 'match-high';
    if (score >= 50) return 'match-mid';
    return 'match-low';
  }

  toggleCompare(event: Event): void {
    event.stopPropagation();
    event.preventDefault();
    this.comparison.toggle(this.opportunity.id);
  }
}
