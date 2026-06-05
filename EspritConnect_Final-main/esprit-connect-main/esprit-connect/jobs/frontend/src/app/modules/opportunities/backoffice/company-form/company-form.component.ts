import { Component, inject, signal, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CompanyService } from '../../services/company.service';

@Component({
  selector: 'app-company-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './company-form.component.html',
  styleUrl: './company-form.component.scss'
})
export class CompanyFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(CompanyService);

  editingId = signal<number | null>(null);
  submitting = signal(false);
  submitError = signal<string | null>(null);

  form: FormGroup = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    sector: [''],
    size: [''],
    website: ['', [Validators.pattern(/^https?:\/\/.+/)]],
    description: ['']
  });

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      const id = Number(idParam);
      this.editingId.set(id);
      this.service.getById(id).subscribe({
        next: c => this.form.patchValue({
          name: c.name,
          sector: c.sector ?? '',
          size: c.size ?? '',
          website: c.website ?? '',
          description: c.description ?? ''
        })
      });
    }
  }

  submit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.submitting.set(true);
    this.submitError.set(null);

    const payload = {
      name: this.form.value.name,
      sector: this.form.value.sector || undefined,
      size: this.form.value.size || undefined,
      website: this.form.value.website || undefined,
      description: this.form.value.description || undefined
    };

    const id = this.editingId();
    const op$ = id ? this.service.update(id, payload) : this.service.create(payload);
    op$.subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigate(['/admin/companies']);
      },
      error: (e: any) => {
        this.submitting.set(false);
        this.submitError.set(e?.error?.message ?? 'Erreur');
      }
    });
  }
}
