import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AlumniService } from '../../services/alumni.service';
import { AuthService } from '../../../../core/auth/auth.service';

@Component({
  selector: 'app-referrals',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './referrals.component.html',
  styleUrl: './referrals.component.scss'
})
export class ReferralsComponent implements OnInit {
  private readonly service = inject(AlumniService);
  readonly auth = inject(AuthService);

  myReferrals = signal<any[]>([]);   // referrals I made (alumni)
  forMe = signal<any[]>([]);          // referrals about me (student)
  loadingMy = signal(false);
  loadingForMe = signal(false);

  isAlumni = computed(() => this.auth.hasRole('ALUMNI', 'ADMIN'));

  ngOnInit(): void {
    this.loadForMe();
    if (this.isAlumni()) this.loadMyReferrals();
  }

  loadMyReferrals(): void {
    this.loadingMy.set(true);
    this.service.myReferrals().subscribe({
      next: list => { this.myReferrals.set(list); this.loadingMy.set(false); },
      error: () => this.loadingMy.set(false)
    });
  }
  loadForMe(): void {
    this.loadingForMe.set(true);
    this.service.referralsForMe().subscribe({
      next: list => { this.forMe.set(list); this.loadingForMe.set(false); },
      error: () => this.loadingForMe.set(false)
    });
  }

  deleteReferral(id: number): void {
    if (!confirm('Supprimer cette recommandation ?')) return;
    this.service.deleteReferral(id).subscribe({
      next: () => this.myReferrals.update(arr => arr.filter(r => r.id !== id))
    });
  }
}
