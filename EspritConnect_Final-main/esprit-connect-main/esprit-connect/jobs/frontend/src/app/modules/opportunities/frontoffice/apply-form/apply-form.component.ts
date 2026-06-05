import { Component, inject, signal, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { OpportunityService } from '../../services/opportunity.service';
import { ApplicationService } from '../../services/application.service';
import { OpportunityDetailDTO } from '../../models/opportunity.model';

@Component({
  selector: 'app-apply-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './apply-form.component.html',
  styleUrl: './apply-form.component.scss'
})
export class ApplyFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly oppService = inject(OpportunityService);
  private readonly appService = inject(ApplicationService);

  opportunity = signal<OpportunityDetailDTO | null>(null);
  cvFile = signal<File | null>(null);
  cvError = signal<string | null>(null);
  submitting = signal(false);
  submitError = signal<string | null>(null);

  // S-IA4 : generation lettre par IA
  generatingLetter = signal(false);
  letterMockMode = signal(false);
  letterGenerated = signal(false);

  form: FormGroup = this.fb.group({
    coverLetter: ['', [Validators.maxLength(2000)]]
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.oppService.getById(id).subscribe({
      next: (o) => this.opportunity.set(o),
      error: () => this.submitError.set('Offre introuvable.')
    });
  }

  onCvSelected(event: Event): void {
    this.cvError.set(null);
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (file.type !== 'application/pdf') {
      this.cvError.set('Le fichier doit être au format PDF.');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.cvError.set('Le CV ne doit pas dépasser 5 Mo.');
      return;
    }
    this.cvFile.set(file);
  }

  generateLetter(): void {
    const opp = this.opportunity();
    if (!opp || this.generatingLetter()) return;

    const current = this.form.value.coverLetter as string;
    if (current && current.trim().length > 20
        && !confirm('Une lettre est déjà rédigée. La remplacer par celle générée par IA ?')) {
      return;
    }

    this.generatingLetter.set(true);
    this.letterGenerated.set(false);
    this.oppService.generateCoverLetter(opp.id).subscribe({
      next: result => {
        this.form.patchValue({ coverLetter: result.coverLetter });
        this.letterMockMode.set(result.mockMode);
        this.letterGenerated.set(true);
        this.generatingLetter.set(false);
      },
      error: (e: any) => {
        this.generatingLetter.set(false);
        alert(e?.error?.message ?? 'Erreur lors de la génération de la lettre.');
      }
    });
  }

  submit(): void {
    const opp = this.opportunity();
    if (!opp || !this.cvFile() || this.form.invalid) {
      if (!this.cvFile()) this.cvError.set('Le CV est obligatoire.');
      return;
    }
    this.submitting.set(true);
    this.submitError.set(null);
    this.appService.apply(opp.id, this.form.value.coverLetter, this.cvFile()!).subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigate(['/me/applications']);
      },
      error: (err) => {
        this.submitting.set(false);
        this.submitError.set(err?.error?.message ?? 'Erreur lors de la candidature.');
        console.error(err);
      }
    });
  }
}
