import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule, Router } from '@angular/router';
import { EvenementService } from '../../services/evenement.service';
import { ModuleNavigationService } from '../../services/module-navigation.service';
import { Evenement, Inscription, InscriptionDTO } from '../../models/evenement.model';
import { EventsSidebarComponent } from '../events-sidebar/events-sidebar.component';

@Component({
  selector: 'app-event-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, EventsSidebarComponent],
  templateUrl: './event-detail.component.html',
  styleUrls: ['./event-detail.component.css']
})
export class EventDetailComponent implements OnInit {
  evenement: Evenement | null = null;
  inscriptions: Inscription[] = [];
  loading = true;
  loadingReg = false;
  errorMsg = '';
  successMsg = '';
  showRsvpForm = false;
  participantActionId: number | null = null;

  rsvpForm: InscriptionDTO = {
    nomParticipant: '',
    prenomParticipant: '',
    emailParticipant: '',
    evenementId: 0
  };

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private evenementService: EvenementService,
    public nav: ModuleNavigationService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      return;
    }

    this.rsvpForm.evenementId = +id;
    this.evenementService.getEvenementById(+id).subscribe({
      next: (ev) => {
        this.evenement = ev;
        this.loading = false;
        this.prepareRsvpForm();
        this.loadInscriptions(+id);
      },
      error: () => {
        this.errorMsg = 'Evenement introuvable.';
        this.loading = false;
      }
    });
  }

  loadInscriptions(id: number): void {
    this.evenementService.getInscriptionsByEvenement(id).subscribe({
      next: (list) => this.inscriptions = list,
      error: () => undefined
    });
  }

  submitRsvp(): void {
    if (!this.rsvpForm.nomParticipant || !this.rsvpForm.prenomParticipant || !this.rsvpForm.emailParticipant) {
      this.errorMsg = 'Tous les champs sont obligatoires.';
      return;
    }

    this.loadingReg = true;
    this.errorMsg = '';
    this.successMsg = '';

    const payload: InscriptionDTO = {
      ...this.rsvpForm,
      participantUserId: this.nav.userId(),
      participantFullName: this.nav.fullName()
    };

    this.evenementService.inscrire(payload).subscribe({
      next: (newInscription) => {
        this.loadingReg = false;
        this.successMsg = newInscription.status === 'PENDING'
          ? 'Votre demande de participation est envoyee au createur de l evenement.'
          : `Inscription confirmee ! Bienvenue ${this.rsvpForm.prenomParticipant} ${this.rsvpForm.nomParticipant} !`;
        this.showRsvpForm = false;
        this.prepareRsvpForm();
        this.loadInscriptions(this.rsvpForm.evenementId);
        setTimeout(() => this.successMsg = '', 4000);
      },
      error: (err) => {
        this.loadingReg = false;
        this.errorMsg = err?.error?.message
          || err?.error
          || err?.message
          || 'Erreur lors de l inscription.';
      }
    });
  }

  confirmerParticipation(inscription: Inscription): void {
    if (!inscription.idInscription) return;

    this.participantActionId = inscription.idInscription;
    this.errorMsg = '';
    this.evenementService.confirmerInscription(inscription.idInscription).subscribe({
      next: () => {
        this.participantActionId = null;
        this.successMsg = 'Participation acceptee. Une notification a ete envoyee a l etudiant.';
        this.loadInscriptions(this.rsvpForm.evenementId);
        setTimeout(() => this.successMsg = '', 3500);
      },
      error: (err) => {
        this.participantActionId = null;
        this.errorMsg = err?.error?.message || 'Impossible d accepter cette participation.';
      }
    });
  }

  refuserParticipation(inscription: Inscription): void {
    if (!inscription.idInscription) return;

    this.participantActionId = inscription.idInscription;
    this.errorMsg = '';
    this.evenementService.refuserInscription(inscription.idInscription).subscribe({
      next: () => {
        this.participantActionId = null;
        this.successMsg = 'Participation refusee. Une notification a ete envoyee a l etudiant.';
        this.loadInscriptions(this.rsvpForm.evenementId);
        setTimeout(() => this.successMsg = '', 3500);
      },
      error: (err) => {
        this.participantActionId = null;
        this.errorMsg = err?.error?.message || 'Impossible de refuser cette participation.';
      }
    });
  }

  annuler(idInscription: number): void {
    if (!this.canManageParticipants || !confirm('Supprimer cette inscription ?')) {
      return;
    }

    this.evenementService.annulerInscription(idInscription).subscribe({
      next: () => {
        this.successMsg = 'Inscription supprimee.';
        this.loadInscriptions(this.rsvpForm.evenementId);
        setTimeout(() => this.successMsg = '', 3000);
      },
      error: () => alert('Erreur lors de la suppression.')
    });
  }

  formatDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('fr-FR', {
      weekday: 'long', day: '2-digit', month: 'long', year: 'numeric'
    });
  }

  formatTime(dateStr: string): string {
    return new Date(dateStr).toLocaleTimeString('fr-FR', {
      hour: '2-digit', minute: '2-digit'
    });
  }

  get registrationLabel(): string {
    switch (this.evenement?.registrationOption) {
      case 'INTERNAL_RSVP': return 'Internal RSVP';
      case 'EXTERNAL_URL': return 'External registration via URL';
      case 'EMBEDDED_FORM': return 'Registration form embedded in description';
      default: return this.evenement?.registrationOption || '';
    }
  }

  get spotsLeft(): string {
    if (!this.evenement?.maxParticipants) return 'Unlimited';
    const left = this.evenement.maxParticipants - this.confirmedInscriptions.length;
    return left > 0 ? `${left} spots left` : 'Complet';
  }

  get participantCount(): number {
    return this.confirmedInscriptions.length;
  }

  get maxParticipants(): number | null {
    return this.evenement?.maxParticipants ?? null;
  }

  get confirmedInscriptions(): Inscription[] {
    return this.inscriptions.filter(ins => ins.status === 'CONFIRMED');
  }

  get pendingInscriptions(): Inscription[] {
    return this.inscriptions.filter(ins => ins.status === 'PENDING');
  }

  get canManageParticipants(): boolean {
    return this.isCreator;
  }

  get canManageEvent(): boolean {
    return this.nav.isAdmin() || this.isCreator;
  }

  get liveCanHost(): boolean {
    return this.canManageEvent;
  }

  get canShowLiveRoom(): boolean {
    return this.evenement?.approvalStatus === 'APPROVED' || !this.evenement?.approvalStatus;
  }

  get isCreator(): boolean {
    if (!this.evenement) return false;
    const userId = this.nav.userId();
    const email = this.nav.email();
    return (userId !== null && this.evenement.creatorUserId === userId)
      || (!!email && !!this.evenement.creatorEmail && email.toLowerCase() === this.evenement.creatorEmail.toLowerCase());
  }

  get hasMyActiveParticipation(): boolean {
    const mine = this.myParticipation;
    return mine?.status === 'PENDING' || mine?.status === 'CONFIRMED';
  }

  get rsvpButtonLabel(): string {
    const mine = this.myParticipation;
    if (mine?.status === 'PENDING') return 'Demande en attente';
    if (mine?.status === 'CONFIRMED') return 'Participation confirmee';
    return this.showRsvpForm ? 'Annuler' : 'Demander a participer';
  }

  get myParticipation(): Inscription | undefined {
    const email = this.nav.email().toLowerCase();
    const userId = this.nav.userId();
    return this.inscriptions.find(ins => {
      const sameUser = userId !== null && ins.participantUserId === userId;
      const sameEmail = !!email && ins.emailParticipant?.toLowerCase() === email;
      return sameUser || sameEmail;
    });
  }

  get canRequestParticipation(): boolean {
    return !this.canManageEvent && !this.hasMyActiveParticipation && this.spotsLeft !== 'Complet';
  }

  toggleRsvp(): void {
    if (!this.canRequestParticipation) return;
    this.prepareRsvpForm();
    this.showRsvpForm = !this.showRsvpForm;
  }

  goBack(): void {
    this.router.navigate(['/events']);
  }

  private prepareRsvpForm(): void {
    const fullName = this.nav.fullName();
    const parts = fullName.split(' ').filter(Boolean);
    this.rsvpForm = {
      nomParticipant: this.rsvpForm.nomParticipant || parts.slice(1).join(' ') || parts[0] || '',
      prenomParticipant: this.rsvpForm.prenomParticipant || parts[0] || '',
      emailParticipant: this.rsvpForm.emailParticipant || this.nav.email(),
      evenementId: this.rsvpForm.evenementId,
      participantUserId: this.nav.userId(),
      participantFullName: fullName
    };
  }
}
