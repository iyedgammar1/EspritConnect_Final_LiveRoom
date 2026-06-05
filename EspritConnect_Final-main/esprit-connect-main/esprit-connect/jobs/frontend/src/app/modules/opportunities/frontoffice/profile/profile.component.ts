import { Component, inject, signal, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { UserSkillService, UserSkillDTO, Skill, ExtractionResult } from '../../services/user-skill.service';
import { SkillLevel } from '../../models/enums';
import { AuthService } from '../../../../core/auth/auth.service';
import { debounceTime, distinctUntilChanged, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(UserSkillService);
  readonly auth = inject(AuthService);

  readonly levels = Object.values(SkillLevel);

  skills = signal<UserSkillDTO[]>([]);
  suggestions = signal<Skill[]>([]);
  loading = signal(false);
  error = signal<string | null>(null);

  // S-IA1 : extraction skills depuis CV
  cvFileName = signal<string | null>(null);
  cvUploading = signal(false);
  cvResult = signal<ExtractionResult | null>(null);
  cvError = signal<string | null>(null);

  form: FormGroup = this.fb.group({
    skillName: ['', [Validators.required, Validators.maxLength(80)]],
    category: [''],
    level: [SkillLevel.INTERMEDIATE, Validators.required],
    yearsExperience: [0, [Validators.min(0), Validators.max(50)]]
  });

  ngOnInit(): void {
    this.load();

    // Autocomplete sur skillName avec debounce
    this.form.get('skillName')!.valueChanges
      .pipe(
        debounceTime(250),
        distinctUntilChanged(),
        switchMap((v: string) => v && v.length >= 1 ? this.service.autocomplete(v) : of([]))
      )
      .subscribe(list => this.suggestions.set(list));
  }

  load(): void {
    this.loading.set(true);
    this.service.mySkills().subscribe({
      next: list => { this.skills.set(list); this.loading.set(false); },
      error: e => { this.loading.set(false); console.error(e); }
    });
  }

  pickSuggestion(s: Skill): void {
    this.form.patchValue({ skillName: s.name, category: s.category ?? '' });
    this.suggestions.set([]);
  }

  add(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.error.set(null);
    this.service.add(this.form.value).subscribe({
      next: created => {
        this.skills.update(arr => [...arr, created]);
        this.form.reset({ skillName: '', category: '', level: SkillLevel.INTERMEDIATE, yearsExperience: 0 });
        this.suggestions.set([]);
      },
      error: (e: any) => this.error.set(e?.error?.message ?? 'Erreur lors de l\'ajout')
    });
  }

  updateLevel(skill: UserSkillDTO, newLevel: string): void {
    this.service.update(skill.id, {
      skillName: skill.skillName,
      level: newLevel as SkillLevel,
      yearsExperience: skill.yearsExperience
    }).subscribe({
      next: updated => this.skills.update(arr => arr.map(s => s.id === updated.id ? updated : s))
    });
  }

  remove(skill: UserSkillDTO): void {
    if (!confirm(`Retirer "${skill.skillName}" de ton profil ?`)) return;
    this.service.remove(skill.id).subscribe({
      next: () => this.skills.update(arr => arr.filter(s => s.id !== skill.id))
    });
  }

  levelClass(level: string): string {
    return 'level-' + level.toLowerCase();
  }

  // ====== S-IA1 : Upload CV pour extraction skills par IA ======

  onCvSelected(event: Event): void {
    this.cvError.set(null);
    this.cvResult.set(null);
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    if (file.type !== 'application/pdf') {
      this.cvError.set('Le fichier doit être au format PDF.');
      input.value = '';
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.cvError.set('Le CV ne doit pas dépasser 5 Mo.');
      input.value = '';
      return;
    }

    this.cvFileName.set(file.name);
    this.cvUploading.set(true);
    this.service.extractFromCv(file).subscribe({
      next: result => {
        this.cvUploading.set(false);
        this.cvResult.set(result);
        // Ajouter les nouvelles skills extraites a la liste affichee
        this.skills.update(arr => [...arr, ...result.added]);
      },
      error: (e: any) => {
        this.cvUploading.set(false);
        this.cvError.set(e?.error?.message ?? 'L\'extraction par IA a échoué.');
      }
    });
    input.value = '';
  }

  dismissCvResult(): void {
    this.cvResult.set(null);
    this.cvFileName.set(null);
  }
}
