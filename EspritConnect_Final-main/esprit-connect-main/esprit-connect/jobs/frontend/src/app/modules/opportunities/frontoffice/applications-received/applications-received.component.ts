import { Component, inject, signal, OnInit, computed } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApplicationDTO, ApplicationService, Page } from '../../services/application.service';
import { OpportunityService } from '../../services/opportunity.service';
import { ApplicationStatus } from '../../models/enums';
import { OpportunityDetailDTO } from '../../models/opportunity.model';
import { RecruiterService } from '../../services/recruiter.service';

interface AiBlock {
  rank?: any;
  cvSummary?: any;
  interviewQuestions?: any;
  suspicious?: any;
  notes?: any[];
  loadingRank?: boolean;
  loadingCv?: boolean;
  loadingQuestions?: boolean;
  loadingSuspicious?: boolean;
  loadingNotes?: boolean;
  newNote?: string;
  showInterview?: boolean;
  interviewSlots?: string;
  interviewMode?: string;
  interviewLink?: string;
  proposingInterview?: boolean;
  inTalentPool?: boolean;
}

@Component({
  selector: 'app-applications-received',
  standalone: true,
  imports: [DatePipe, RouterLink, FormsModule],
  templateUrl: './applications-received.component.html',
  styleUrl: './applications-received.component.scss'
})
export class ApplicationsReceivedComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly appService = inject(ApplicationService);
  private readonly oppService = inject(OpportunityService);
  private readonly recruiter = inject(RecruiterService);

  opportunityId = 0;
  opportunity = signal<OpportunityDetailDTO | null>(null);
  page = signal<Page<ApplicationDTO> | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);

  // R-M6 bulk selection
  selected = signal<Set<number>>(new Set());
  bulkStatusValue = signal<string>('REVIEWING');
  bulkApplying = signal(false);

  // AI / notes state per application
  blocks = signal<Map<number, AiBlock>>(new Map());

  // Expanded panel
  expanded = signal<Set<number>>(new Set());

  selectedCount = computed(() => this.selected().size);

  ngOnInit(): void {
    this.opportunityId = Number(this.route.snapshot.paramMap.get('id'));
    this.oppService.getById(this.opportunityId).subscribe({
      next: o => this.opportunity.set(o)
    });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.appService.applicationsForOpportunity(this.opportunityId).subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: (e: any) => {
        this.error.set(e?.status === 403
          ? 'Tu n\'es pas autorisé à voir les candidatures de cette offre.'
          : 'Erreur lors du chargement.');
        this.loading.set(false);
      }
    });
  }

  updateStatus(app: ApplicationDTO, newStatus: string): void {
    if (newStatus === app.status) return;
    this.appService.updateStatus(app.id, newStatus as ApplicationStatus).subscribe({
      next: updated => this.page.update(p => {
        if (!p) return p;
        return { ...p, content: p.content.map(a => a.id === app.id ? updated : a) };
      }),
      error: (e: any) => alert(e?.error?.message ?? 'Transition de statut invalide')
    });
  }

  statusClass(status: string): string { return 'status-' + status.toLowerCase(); }

  /** Préfixe /api si l'URL stockée ne l'a pas (compat. CV uploadés avant le fix). */
  cvHref(url: string): string {
    if (!url) return '';
    return url.startsWith('/api/') ? url : url.replace(/^\/?files\//, '/api/files/');
  }

  /* ============ R-M6 Bulk ============ */
  toggleSelect(id: number): void {
    this.selected.update(s => {
      const ns = new Set(s);
      if (ns.has(id)) ns.delete(id); else ns.add(id);
      return ns;
    });
  }
  isSelected(id: number): boolean { return this.selected().has(id); }
  toggleSelectAll(): void {
    const p = this.page();
    if (!p) return;
    const allIds = p.content.map(a => a.id);
    this.selected.update(s => s.size === allIds.length ? new Set() : new Set(allIds));
  }
  applyBulk(): void {
    const ids = Array.from(this.selected());
    if (ids.length === 0) return;
    if (!confirm(`Changer le statut de ${ids.length} candidature(s) vers ${this.bulkStatusValue()} ?`)) return;
    this.bulkApplying.set(true);
    this.recruiter.bulkStatus(ids, this.bulkStatusValue()).subscribe({
      next: () => { this.bulkApplying.set(false); this.selected.set(new Set()); this.load(); },
      error: () => this.bulkApplying.set(false)
    });
  }

  /* ============ Expand panel ============ */
  togglePanel(appId: number): void {
    this.expanded.update(s => {
      const ns = new Set(s);
      if (ns.has(appId)) ns.delete(appId); else ns.add(appId);
      return ns;
    });
    if (!this.getBlock(appId).notes) this.loadNotes(appId);
  }
  isExpanded(id: number): boolean { return this.expanded().has(id); }

  getBlock(appId: number): AiBlock {
    const b = this.blocks().get(appId);
    if (b) return b;
    const fresh: AiBlock = { interviewMode: 'ONLINE', interviewLink: '' };
    this.blocks.update(m => { const nm = new Map(m); nm.set(appId, fresh); return nm; });
    return fresh;
  }
  private updateBlock(appId: number, patch: Partial<AiBlock>): void {
    this.blocks.update(m => {
      const nm = new Map(m);
      const cur = nm.get(appId) ?? {};
      nm.set(appId, { ...cur, ...patch });
      return nm;
    });
  }

  /* ============ R-IA2 Rank ============ */
  runRank(appId: number): void {
    this.updateBlock(appId, { loadingRank: true });
    this.recruiter.aiRank(appId).subscribe({
      next: r => this.updateBlock(appId, { rank: r, loadingRank: false }),
      error: () => this.updateBlock(appId, { loadingRank: false })
    });
  }

  /* ============ R-IA3 CV summary ============ */
  runCvSummary(appId: number): void {
    this.updateBlock(appId, { loadingCv: true });
    this.recruiter.aiCvSummary(appId).subscribe({
      next: r => this.updateBlock(appId, { cvSummary: r, loadingCv: false }),
      error: () => this.updateBlock(appId, { loadingCv: false })
    });
  }

  /* ============ R-IA4 Interview questions ============ */
  runInterviewQuestions(appId: number): void {
    this.updateBlock(appId, { loadingQuestions: true });
    this.recruiter.aiInterviewQuestions(appId).subscribe({
      next: r => this.updateBlock(appId, { interviewQuestions: r, loadingQuestions: false }),
      error: () => this.updateBlock(appId, { loadingQuestions: false })
    });
  }

  /* ============ R-IA5 Suspicious ============ */
  runSuspicious(appId: number): void {
    this.updateBlock(appId, { loadingSuspicious: true });
    this.recruiter.aiSuspicious(appId).subscribe({
      next: r => this.updateBlock(appId, { suspicious: r, loadingSuspicious: false }),
      error: () => this.updateBlock(appId, { loadingSuspicious: false })
    });
  }

  /* ============ R-M3 Notes ============ */
  loadNotes(appId: number): void {
    this.updateBlock(appId, { loadingNotes: true });
    this.recruiter.listNotes(appId).subscribe({
      next: list => this.updateBlock(appId, { notes: list, loadingNotes: false }),
      error: () => this.updateBlock(appId, { loadingNotes: false, notes: [] })
    });
  }
  addNote(appId: number): void {
    const b = this.getBlock(appId);
    const content = (b.newNote ?? '').trim();
    if (!content) return;
    this.recruiter.addNote(appId, content).subscribe({
      next: n => {
        this.updateBlock(appId, { notes: [n, ...(b.notes ?? [])], newNote: '' });
      }
    });
  }
  removeNote(appId: number, noteId: number): void {
    if (!confirm('Supprimer cette note ?')) return;
    this.recruiter.removeNote(noteId).subscribe({
      next: () => {
        const b = this.getBlock(appId);
        this.updateBlock(appId, { notes: (b.notes ?? []).filter(n => n.id !== noteId) });
      }
    });
  }
  updateNewNote(appId: number, val: string): void { this.updateBlock(appId, { newNote: val }); }

  /* ============ R-M4 Talent pool ============ */
  addToTalentPool(app: ApplicationDTO): void {
    this.recruiter.addToTalentPool(app.candidateId).subscribe({
      next: () => { this.updateBlock(app.id, { inTalentPool: true }); alert('Candidat ajouté au talent pool'); },
      error: e => { if (e?.status === 409) { alert('Déjà dans ton talent pool'); this.updateBlock(app.id, { inTalentPool: true }); } }
    });
  }

  /* ============ R-M7 Interview ============ */
  toggleInterviewForm(appId: number): void {
    const b = this.getBlock(appId);
    this.updateBlock(appId, { showInterview: !b.showInterview });
  }
  proposeInterview(appId: number): void {
    const b = this.getBlock(appId);
    const slotsRaw = (b.interviewSlots ?? '').split(',').map(s => s.trim()).filter(s => s);
    if (slotsRaw.length === 0) { alert('Indique au moins un créneau (format ISO ex: 2026-06-01T10:00:00)'); return; }
    this.updateBlock(appId, { proposingInterview: true });
    this.recruiter.proposeInterview(appId, {
      slots: slotsRaw,
      mode: b.interviewMode,
      locationOrLink: b.interviewLink
    }).subscribe({
      next: () => { this.updateBlock(appId, { proposingInterview: false, showInterview: false }); alert('Entretien proposé !'); },
      error: () => this.updateBlock(appId, { proposingInterview: false })
    });
  }
  updateInterviewSlots(appId: number, val: string): void { this.updateBlock(appId, { interviewSlots: val }); }
  updateInterviewMode(appId: number, val: string): void { this.updateBlock(appId, { interviewMode: val }); }
  updateInterviewLink(appId: number, val: string): void { this.updateBlock(appId, { interviewLink: val }); }

  /* ============ Helpers ============ */
  scoreColor(score: number | undefined): string {
    if (!score) return '#94a3b8';
    if (score >= 75) return '#22c55e';
    if (score >= 50) return '#f59e0b';
    return '#ef4444';
  }
}
