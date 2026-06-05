import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RecruiterService } from '../../services/recruiter.service';

@Component({
  selector: 'app-recruiter-dashboard',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './recruiter-dashboard.component.html',
  styleUrl: './recruiter-dashboard.component.scss'
})
export class RecruiterDashboardComponent implements OnInit {
  private readonly service = inject(RecruiterService);

  stats = signal<any>(null);
  loading = signal(false);
  // R-IA6 Salary benchmark
  benchmarkInput = signal<{ title: string; contractType: string; location: string }>({ title: 'Dev Java Senior', contractType: 'CDI', location: 'Tunis' });
  benchmark = signal<any>(null);
  benchmarkLoading = signal(false);

  ngOnInit(): void {
    this.loading.set(true);
    this.service.dashboard().subscribe({
      next: r => { this.stats.set(r); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  runBenchmark(): void {
    this.benchmarkLoading.set(true);
    this.service.aiSalaryBenchmark(this.benchmarkInput()).subscribe({
      next: r => { this.benchmark.set(r); this.benchmarkLoading.set(false); },
      error: () => this.benchmarkLoading.set(false)
    });
  }

  updateInput(field: 'title' | 'contractType' | 'location', val: string): void {
    this.benchmarkInput.update(b => ({ ...b, [field]: val }));
  }
}
