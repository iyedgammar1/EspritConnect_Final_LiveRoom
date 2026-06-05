import { Component, inject, signal, computed, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { OpportunityService } from '../../services/opportunity.service';
import { CompanyService } from '../../services/company.service';
import { CompanyDTO } from '../../models/opportunity.model';
import { ContractType, OpportunityType } from '../../models/enums';

@Component({
  selector: 'app-opportunity-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './opportunity-form.component.html',
  styleUrl: './opportunity-form.component.scss'
})
export class OpportunityFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly oppService = inject(OpportunityService);
  private readonly companyService = inject(CompanyService);

  readonly opportunityTypes = Object.values(OpportunityType);
  readonly contractTypes = Object.values(ContractType);

  editingId = signal<number | null>(null);
  companies = signal<CompanyDTO[]>([]);
  verifiedCompanies = computed(() => this.companies().filter(c => c.verified));
  loading = signal(false);
  submitting = signal(false);
  submitError = signal<string | null>(null);

  // Date par defaut : aujourd'hui + 30 jours
  private get defaultExpiresAt(): string {
    const d = new Date();
    d.setDate(d.getDate() + 30);
    return d.toISOString().slice(0, 16);
  }

  form: FormGroup = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', [Validators.required, Validators.minLength(50)]],
    type: ['JOB', Validators.required],
    contractType: [''],
    location: [''],
    salary: [null],
    companyId: [null, Validators.required],
    categoryId: [null],
    expiresAt: [this.defaultExpiresAt, Validators.required]
  });

  ngOnInit(): void {
    this.companyService.list().subscribe({
      next: p => this.companies.set(p.content)
    });

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      const id = Number(idParam);
      this.editingId.set(id);
      this.loading.set(true);
      this.oppService.getById(id).subscribe({
        next: opp => {
          this.form.patchValue({
            title: opp.title,
            description: opp.description,
            type: opp.type,
            contractType: opp.contractType ?? '',
            location: opp.location ?? '',
            salary: opp.salary ?? null,
            companyId: opp.company.id,
            categoryId: opp.category?.id ?? null,
            expiresAt: opp.expiresAt.slice(0, 16)
          });
          this.loading.set(false);
        },
        error: () => { this.submitError.set('Impossible de charger l\'offre.'); this.loading.set(false); }
      });
    }
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.submitError.set(null);

    const v = this.form.value;
    const payload = {
      title: v.title,
      description: v.description,
      type: v.type,
      contractType: v.contractType || undefined,
      location: v.location || undefined,
      salary: v.salary ?? undefined,
      companyId: v.companyId,
      categoryId: v.categoryId ?? undefined,
      expiresAt: v.expiresAt,
      alumniOnly: false
    };

    const editId = this.editingId();
    const op$ = editId
      ? this.oppService.update(editId, payload)
      : this.oppService.create(payload);

    op$.subscribe({
      next: (opp) => {
        this.submitting.set(false);
        this.router.navigate(['/jobs', opp.id]);
      },
      error: (e: any) => {
        this.submitting.set(false);
        const apiError = e?.error;
        if (apiError && typeof apiError === 'object' && !apiError.code) {
          // map d'erreurs de validation : afficher tout
          this.submitError.set(Object.entries(apiError).map(([k, v]) => `${k}: ${v}`).join(' · '));
        } else {
          this.submitError.set(apiError?.message ?? 'Erreur lors de l\'enregistrement.');
        }
      }
    });
  }
}
