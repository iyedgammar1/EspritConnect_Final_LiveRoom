import { Component, inject, signal, computed, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { MatchScoreDTO, OpportunityService } from '../../services/opportunity.service';
import { BookmarkService } from '../../services/bookmark.service';
import { OpportunityDetailDTO } from '../../models/opportunity.model';
import { AuthService } from '../../../../core/auth/auth.service';
import { RecruiterService } from '../../services/recruiter.service';
import { AlumniService } from '../../services/alumni.service';

@Component({
  selector: 'app-opportunity-detail',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './opportunity-detail.component.html',
  styleUrl: './opportunity-detail.component.scss'
})
export class OpportunityDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(OpportunityService);
  private readonly bookmarks = inject(BookmarkService);
  private readonly sanitizer = inject(DomSanitizer);
  readonly auth = inject(AuthService);
  private readonly recruiter = inject(RecruiterService);
  private readonly alumniSvc = inject(AlumniService);

  opportunity = signal<OpportunityDetailDTO | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);
  bookmarkBusy = signal(false);

  // S-IA2 : match score (uniquement pour STUDENT/ALUMNI)
  match = signal<MatchScoreDTO | null>(null);
  matchLoading = signal(false);

  // R-IA7 : detection de doublons
  duplicates = signal<any | null>(null);
  duplicatesLoading = signal(false);
  showDuplicates = signal(false);

  // A-IA2 : reco candidats a parrainer
  referCandidates = signal<any | null>(null);
  referLoading = signal(false);
  showRefer = signal(false);
  referMessage = signal<string>('');

  isAlumni = computed(() => this.auth.hasRole('ALUMNI', 'ADMIN'));

  canApply = computed(() => this.auth.hasRole('STUDENT', 'ALUMNI'));
  canEdit = computed(() => {
    const opp = this.opportunity();
    const u = this.auth.user();
    if (!opp || !u) return false;
    return u.role === 'ADMIN' || (u.id === opp.postedById && (u.role === 'RECRUITER' || u.role === 'ALUMNI'));
  });

  mapUrl = computed<SafeResourceUrl | null>(() => {
    const opp = this.opportunity();
    if (!opp?.location) return null;
    const query = encodeURIComponent(opp.location);
    const url = `https://maps.google.com/maps?q=${query}&t=&z=13&ie=UTF8&iwloc=&output=embed`;
    return this.sanitizer.bypassSecurityTrustResourceUrl(url);
  });

  initials = computed(() => {
    const name = this.opportunity()?.company?.name ?? this.opportunity()?.companyName ?? '?';
    return name.split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isFinite(id) || id <= 0) {
      this.error.set('Identifiant invalide'); return;
    }
    this.load(id);
  }

  private load(id: number): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.getById(id).subscribe({
      next: o => {
        this.opportunity.set(o);
        this.loading.set(false);
        this.loadMatchScore(id);
      },
      error: e => {
        this.error.set(e?.status === 404 ? 'Cette opportunité est introuvable.' : 'Impossible de charger.');
        this.loading.set(false);
      }
    });
  }

  private loadMatchScore(id: number): void {
    if (!this.auth.hasRole('STUDENT', 'ALUMNI')) return;
    this.matchLoading.set(true);
    this.service.getMatchScore(id).subscribe({
      next: m => { this.match.set(m); this.matchLoading.set(false); },
      error: () => this.matchLoading.set(false)
    });
  }

  matchClass(score: number): string {
    if (score >= 80) return 'match-high';
    if (score >= 50) return 'match-mid';
    return 'match-low';
  }

  apply(): void {
    const opp = this.opportunity();
    if (!opp) return;
    if (opp.alreadyApplied) { alert('Tu as déjà postulé à cette offre.'); return; }
    this.router.navigate(['/jobs', opp.id, 'apply']);
  }

  toggleBookmark(): void {
    const opp = this.opportunity();
    if (!opp || this.bookmarkBusy()) return;
    this.bookmarkBusy.set(true);

    const onOk = () => {
      this.opportunity.update(o => o ? ({ ...o, bookmarked: !o.bookmarked }) : o);
      this.bookmarkBusy.set(false);
    };
    const onErr = (e: any) => {
      this.bookmarkBusy.set(false);
      alert(e?.error?.message ?? 'Erreur favori');
    };

    if (opp.bookmarked) {
      this.bookmarks.remove(opp.id).subscribe({ next: onOk, error: onErr });
    } else {
      this.bookmarks.add(opp.id).subscribe({ next: onOk, error: onErr });
    }
  }

  deleteOpportunity(): void {
    const opp = this.opportunity();
    if (!opp || !confirm(`Supprimer "${opp.title}" et toutes ses candidatures/favoris liés ?`)) return;
    this.service.delete(opp.id).subscribe({
      next: () => this.router.navigate(['/jobs']),
      error: e => alert(e?.error?.message ?? 'Erreur lors de la suppression')
    });
  }

  viewApplications(): void {
    const opp = this.opportunity();
    if (!opp) return;
    this.router.navigate(['/jobs', opp.id, 'applications']);
  }

  // R-IA7 : detecter offres ressemblantes
  detectDuplicates(): void {
    const opp = this.opportunity();
    if (!opp) return;
    this.showDuplicates.set(true);
    if (this.duplicates() !== null) return;
    this.duplicatesLoading.set(true);
    this.recruiter.aiDuplicates(opp.id).subscribe({
      next: r => { this.duplicates.set(r); this.duplicatesLoading.set(false); },
      error: () => this.duplicatesLoading.set(false)
    });
  }

  // A-IA2 : reco candidats a parrainer
  loadReferCandidates(): void {
    const opp = this.opportunity();
    if (!opp) return;
    this.showRefer.set(true);
    if (this.referCandidates() !== null) return;
    this.referLoading.set(true);
    this.alumniSvc.aiReferCandidates(opp.id).subscribe({
      next: r => { this.referCandidates.set(r); this.referLoading.set(false); },
      error: () => this.referLoading.set(false)
    });
  }

  recommendCandidate(studentId: number, name: string): void {
    const opp = this.opportunity();
    if (!opp) return;
    const msg = prompt(`Message pour la recommandation de ${name} ?`, this.referMessage());
    if (msg === null) return;
    this.alumniSvc.createReferral({ studentId, opportunityId: opp.id, message: msg }).subscribe({
      next: () => alert(`${name} recommandé(e) avec succès !`),
      error: e => alert(e?.error?.message ?? 'Déjà recommandé ou erreur')
    });
  }
}
