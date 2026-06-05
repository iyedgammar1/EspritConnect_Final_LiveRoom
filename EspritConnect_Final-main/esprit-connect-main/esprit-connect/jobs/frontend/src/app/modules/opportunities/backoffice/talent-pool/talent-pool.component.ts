import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RecruiterService } from '../../services/recruiter.service';

@Component({
  selector: 'app-talent-pool',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './talent-pool.component.html',
  styleUrl: './talent-pool.component.scss'
})
export class TalentPoolComponent implements OnInit {
  private readonly service = inject(RecruiterService);

  entries = signal<any[]>([]);
  loading = signal(false);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.service.talentPoolList().subscribe({
      next: list => { this.entries.set(list); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  remove(e: any): void {
    if (!confirm(`Retirer "${e.candidateName}" du talent pool ?`)) return;
    this.service.removeFromTalentPool(e.candidateId).subscribe({
      next: () => this.entries.update(arr => arr.filter(x => x.candidateId !== e.candidateId))
    });
  }
}
