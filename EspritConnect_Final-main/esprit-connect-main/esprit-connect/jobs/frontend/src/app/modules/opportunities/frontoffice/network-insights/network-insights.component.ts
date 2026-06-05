import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { AlumniService } from '../../services/alumni.service';

@Component({
  selector: 'app-network-insights',
  standalone: true,
  imports: [DecimalPipe],
  templateUrl: './network-insights.component.html',
  styleUrl: './network-insights.component.scss'
})
export class NetworkInsightsComponent implements OnInit {
  private readonly service = inject(AlumniService);

  insights = signal<any | null>(null);
  loading = signal(false);

  ngOnInit(): void {
    this.loading.set(true);
    this.service.aiNetworkInsights().subscribe({
      next: r => { this.insights.set(r); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  refresh(): void { this.ngOnInit(); }

  byTypeKeys(): string[] {
    const i = this.insights();
    return i?.byType ? Object.keys(i.byType) : [];
  }

  byTypeMax(): number {
    const i = this.insights();
    if (!i?.byType) return 1;
    const vals = Object.values(i.byType) as number[];
    return Math.max(...vals, 1);
  }
}
