import { Injectable, computed, signal } from '@angular/core';

const STORAGE_KEY = 'opportunities.comparison';
const MAX_COMPARE = 3;

/**
 * Service signal-based pour gerer la selection d'offres a comparer (S-M3).
 * Stocke en sessionStorage pour persister entre les pages.
 */
@Injectable({ providedIn: 'root' })
export class ComparisonService {

  private readonly _ids = signal<number[]>(this.load());

  readonly ids = this._ids.asReadonly();
  readonly count = computed(() => this._ids().length);
  readonly canAddMore = computed(() => this._ids().length < MAX_COMPARE);

  toggle(id: number): void {
    const current = this._ids();
    if (current.includes(id)) {
      this._save(current.filter(x => x !== id));
    } else if (current.length < MAX_COMPARE) {
      this._save([...current, id]);
    } else {
      alert(`Tu peux comparer ${MAX_COMPARE} offres maximum. Retire-en une avant d'en ajouter une autre.`);
    }
  }

  has(id: number): boolean {
    return this._ids().includes(id);
  }

  clear(): void {
    this._save([]);
  }

  remove(id: number): void {
    this._save(this._ids().filter(x => x !== id));
  }

  private load(): number[] {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : [];
    } catch { return []; }
  }

  private _save(ids: number[]): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(ids));
    this._ids.set(ids);
  }
}
