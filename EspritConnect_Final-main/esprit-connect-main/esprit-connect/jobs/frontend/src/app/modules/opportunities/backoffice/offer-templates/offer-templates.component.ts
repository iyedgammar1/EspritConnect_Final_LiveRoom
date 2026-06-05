import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, SlicePipe } from '@angular/common';
import { RecruiterService } from '../../services/recruiter.service';

@Component({
  selector: 'app-offer-templates',
  standalone: true,
  imports: [FormsModule, DatePipe, SlicePipe],
  templateUrl: './offer-templates.component.html',
  styleUrl: './offer-templates.component.scss'
})
export class OfferTemplatesComponent implements OnInit {
  private readonly service = inject(RecruiterService);

  templates = signal<any[]>([]);
  loading = signal(false);

  // formulaire d'ajout
  newTpl = signal<any>({ name: '', titleTemplate: '', descriptionTemplate: '', type: 'JOB', contractType: 'CDI' });
  creating = signal(false);

  // R-IA1 generation IA
  iaInput = signal({ title: '', skills: '', contractType: 'CDI', location: 'Tunis' });
  iaGenerating = signal(false);
  iaResult = signal<string>('');

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.service.listTemplates().subscribe({
      next: list => { this.templates.set(list); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  create(): void {
    const t = this.newTpl();
    if (!t.name) return;
    this.creating.set(true);
    this.service.createTemplate(t).subscribe({
      next: created => {
        this.templates.update(arr => [created, ...arr]);
        this.newTpl.set({ name: '', titleTemplate: '', descriptionTemplate: '', type: 'JOB', contractType: 'CDI' });
        this.creating.set(false);
      },
      error: () => this.creating.set(false)
    });
  }

  remove(t: any): void {
    if (!confirm(`Supprimer le template "${t.name}" ?`)) return;
    this.service.deleteTemplate(t.id).subscribe({
      next: () => this.templates.update(arr => arr.filter(x => x.id !== t.id))
    });
  }

  generateWithIa(): void {
    const v = this.iaInput();
    this.iaGenerating.set(true);
    this.iaResult.set('');
    this.service.aiGenDescription({
      title: v.title || 'Poste',
      company: 'Mon entreprise',
      skills: v.skills.split(',').map(s => s.trim()).filter(s => s),
      contractType: v.contractType,
      location: v.location
    }).subscribe({
      next: r => {
        this.iaResult.set(r.description || '');
        this.newTpl.update(t => ({ ...t, descriptionTemplate: r.description, titleTemplate: v.title }));
        this.iaGenerating.set(false);
      },
      error: () => this.iaGenerating.set(false)
    });
  }

  updateNewTpl(field: string, val: string): void {
    this.newTpl.update(t => ({ ...t, [field]: val }));
  }
  updateIaInput(field: string, val: string): void {
    this.iaInput.update(t => ({ ...t, [field]: val }));
  }
}
