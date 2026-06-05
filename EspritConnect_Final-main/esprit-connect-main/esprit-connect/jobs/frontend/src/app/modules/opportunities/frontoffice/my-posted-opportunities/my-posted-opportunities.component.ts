import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { OpportunityService } from '../../services/opportunity.service';
import { OpportunityListDTO, Page } from '../../models/opportunity.model';
import { OpportunityCardComponent } from '../../shared/opportunity-card/opportunity-card.component';

@Component({
  selector: 'app-my-posted-opportunities',
  standalone: true,
  imports: [RouterLink, OpportunityCardComponent],
  templateUrl: './my-posted-opportunities.component.html',
  styleUrl: './my-posted-opportunities.component.scss'
})
export class MyPostedOpportunitiesComponent implements OnInit {
  private readonly service = inject(OpportunityService);

  page = signal<Page<OpportunityListDTO> | null>(null);
  loading = signal(false);

  ngOnInit(): void {
    this.loading.set(true);
    this.service.myOpportunities().subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: () => { this.loading.set(false); }
    });
  }
}
