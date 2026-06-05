import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GapAnalysis, UserSkillService } from '../../services/user-skill.service';
import { SkillLevel } from '../../models/enums';

@Component({
  selector: 'app-skills-gap',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './skills-gap.component.html',
  styleUrl: './skills-gap.component.scss'
})
export class SkillsGapComponent implements OnInit {
  private readonly service = inject(UserSkillService);

  analysis = signal<GapAnalysis | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);
  addingSkill = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.skillsGap().subscribe({
      next: g => { this.analysis.set(g); this.loading.set(false); },
      error: e => {
        this.error.set(e?.error?.message ?? 'Erreur lors de l\'analyse.');
        this.loading.set(false);
      }
    });
  }

  addToMySkills(skillName: string, category?: string): void {
    this.addingSkill.set(skillName);
    this.service.add({
      skillName,
      category,
      level: SkillLevel.BEGINNER,
      yearsExperience: 0
    }).subscribe({
      next: () => {
        this.addingSkill.set(null);
        // Retirer ce gap de la liste (l'utilisateur l'a maintenant)
        this.analysis.update(a => {
          if (!a) return a;
          return { ...a, topGaps: a.topGaps.filter(g => g.skill !== skillName) };
        });
      },
      error: () => {
        this.addingSkill.set(null);
        // 409 si deja presente, ok on retire quand meme
        this.analysis.update(a => {
          if (!a) return a;
          return { ...a, topGaps: a.topGaps.filter(g => g.skill !== skillName) };
        });
      }
    });
  }

  freqClass(percentage: number): string {
    if (percentage >= 75) return 'freq-high';
    if (percentage >= 40) return 'freq-mid';
    return 'freq-low';
  }
}
