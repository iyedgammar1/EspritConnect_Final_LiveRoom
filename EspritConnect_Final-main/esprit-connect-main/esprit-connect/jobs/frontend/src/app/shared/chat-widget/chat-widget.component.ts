import { Component, ElementRef, ViewChild, inject, signal, computed, AfterViewChecked, OnInit, OnDestroy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ChatService, ChatTurn } from '../../modules/opportunities/services/chat.service';
import { AuthService } from '../../core/auth/auth.service';

interface ChatMessage extends ChatTurn {
  timestamp: number;
}

interface Suggestion {
  label: string;
  prompt: string;
  icon: string;
}

const SUGGESTIONS_STUDENT: Suggestion[] = [
  { label: 'Quel stage me convient ?',          prompt: 'Quel stage me convient le mieux selon mon profil ?',                icon: 'briefcase-fill' },
  { label: 'Améliorer mon CV',                  prompt: 'Comment améliorer mon CV pour qu\'il sorte du lot ?',               icon: 'file-earmark-text-fill' },
  { label: 'Préparer un entretien',             prompt: 'Comment me préparer à un entretien technique en 1 semaine ?',       icon: 'mic-fill' },
  { label: 'Compétences à apprendre',           prompt: 'Quelles compétences me manquent pour les offres que je vise ?',     icon: 'graph-up-arrow' },
  { label: 'Salaire junior dev Tunisie',        prompt: 'Salaire moyen pour un développeur junior en Tunisie en 2026 ?',     icon: 'cash-coin' },
  { label: 'Gérer le stress',                   prompt: 'Comment gérer le stress avant un entretien important ?',            icon: 'heart-pulse-fill' },
];

const SUGGESTIONS_ALUMNI: Suggestion[] = [
  { label: 'Évoluer dans ma carrière',          prompt: 'Comment passer de junior à senior en 3 ans en Tunisie ?',           icon: 'graph-up-arrow' },
  { label: 'Recommander un étudiant',           prompt: 'Comment bien rédiger une recommandation pour un étudiant ?',        icon: 'link-45deg' },
  { label: 'Négocier mon salaire',              prompt: 'Comment négocier une augmentation de 15-20% ?',                     icon: 'cash-coin' },
  { label: 'Construire mon réseau pro',         prompt: 'Quels conseils pour développer mon réseau alumni efficacement ?',   icon: 'people-fill' },
];

const SUGGESTIONS_RECRUITER: Suggestion[] = [
  { label: 'Bien rédiger une offre',            prompt: 'Quels sont les ingrédients d\'une offre d\'emploi attractive ?',    icon: 'megaphone-fill' },
  { label: 'Détecter les bons profils',         prompt: 'Quels signaux suivre pour repérer les meilleurs candidats ?',       icon: 'binoculars-fill' },
  { label: 'Salaires marché tunisien',          prompt: 'Fourchettes salariales actuelles pour les profils IT en Tunisie ?', icon: 'cash-coin' },
];

const SUGGESTIONS_DEFAULT = SUGGESTIONS_STUDENT;

/** Mini-rendu markdown : **gras**, *italique*, `code`, sauts de ligne, listes "- ". */
function renderMarkdown(text: string): string {
  if (!text) return '';
  let html = escapeHtml(text);
  // bold **xxx**
  html = html.replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>');
  // italic *xxx* (mais pas si c'est une puce)
  html = html.replace(/(^|[^\*])\*([^*\n]+)\*/g, '$1<em>$2</em>');
  // inline code `xxx`
  html = html.replace(/`([^`\n]+)`/g, '<code>$1</code>');
  // listes "- " au début de ligne
  html = html.replace(/(^|\n)- ([^\n]+)/g, '$1<li>$2</li>');
  if (/<li>/.test(html)) {
    html = html.replace(/(<li>[\s\S]*?<\/li>)/, '<ul>$1</ul>');
    html = html.replace(/<\/ul>\s*<ul>/g, '');
  }
  // line breaks
  html = html.replace(/\n/g, '<br>');
  return html;
}

function escapeHtml(s: string): string {
  return s
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

/** Détecte les [actions] dans la réponse et renvoie un mapping action -> route. */
const ACTION_MAP: Record<string, { route: string; label: string; icon: string }> = {
  profile:      { route: '/me/profile',      label: 'Mon profil',         icon: 'person-circle' },
  'skills-gap': { route: '/me/skills-gap',   label: 'Skills Gap (IA)',    icon: 'graph-up-arrow' },
  jobs:         { route: '/jobs',            label: 'Voir les offres',    icon: 'briefcase-fill' },
  'my-apps':    { route: '/me/applications', label: 'Mes candidatures',   icon: 'file-earmark-text-fill' },
  bookmarks:    { route: '/me/bookmarks',    label: 'Mes favoris',        icon: 'bookmark-heart-fill' },
  compare:      { route: '/compare',         label: 'Comparer des offres', icon: 'table' },
};

@Component({
  selector: 'app-chat-widget',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './chat-widget.component.html',
  styleUrl: './chat-widget.component.scss'
})
export class ChatWidgetComponent implements OnInit, OnDestroy, AfterViewChecked {

  @ViewChild('msgList') msgList?: ElementRef<HTMLDivElement>;
  @ViewChild('msgInput') msgInput?: ElementRef<HTMLInputElement>;

  private readonly chatService = inject(ChatService);
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  open = signal(false);
  input = signal('');
  sending = signal(false);
  mockMode = signal<boolean | null>(null);
  unreadCount = signal(0);

  /** true quand le widget est chargé dans un iframe (mode embedded Social) */
  readonly isEmbedded = signal(false);

  private readonly msgHandler = (e: MessageEvent) => {
    if (e.data?.type === 'esprit-coach-toggle') this.toggleOpen();
  };

  ngOnInit(): void {
    try { this.isEmbedded.set(window.self !== window.top); } catch { this.isEmbedded.set(true); }
    window.addEventListener('message', this.msgHandler);
  }

  ngOnDestroy(): void {
    window.removeEventListener('message', this.msgHandler);
  }

  /** Suggestions adaptées au rôle. */
  readonly suggestions = computed<Suggestion[]>(() => {
    switch (this.auth.role()) {
      case 'STUDENT':   return SUGGESTIONS_STUDENT;
      case 'ALUMNI':    return SUGGESTIONS_ALUMNI;
      case 'RECRUITER': return SUGGESTIONS_RECRUITER;
      default:          return SUGGESTIONS_DEFAULT;
    }
  });

  showWidget = computed(() => this.auth.isLoggedIn());

  /** Persistence par utilisateur (clé incluant userId+role). */
  private storageKey = computed(() => {
    const u = this.auth.user();
    return u ? `esprit-coach.history.${u.role}.${u.id}` : 'esprit-coach.history.guest';
  });

  messages = signal<ChatMessage[]>(this.loadHistory());
  hasMessages = computed(() => this.messages().length > 0);

  private shouldScroll = false;

  ngAfterViewChecked(): void {
    if (this.shouldScroll && this.msgList) {
      this.msgList.nativeElement.scrollTop = this.msgList.nativeElement.scrollHeight;
      this.shouldScroll = false;
    }
  }

  toggleOpen(): void {
    this.open.update(v => !v);
    if (this.open()) {
      this.unreadCount.set(0);
      // recharger l'historique au cas où le user a changé
      this.messages.set(this.loadHistory());
      setTimeout(() => this.msgInput?.nativeElement.focus(), 100);
    }
  }

  send(predefined?: string): void {
    const text = (predefined ?? this.input()).trim();
    if (!text || this.sending()) return;

    const userMsg: ChatMessage = { role: 'user', content: text, timestamp: Date.now() };
    this.messages.update(arr => [...arr, userMsg]);
    this.input.set('');
    this.sending.set(true);
    this.shouldScroll = true;
    this.saveHistory();

    const history: ChatTurn[] = this.messages()
      .slice(0, -1)
      .map(m => ({ role: m.role, content: m.content }));

    this.chatService.send({ message: text, history }).subscribe({
      next: r => {
        const replyMsg: ChatMessage = { role: 'assistant', content: r.reply, timestamp: Date.now() };
        this.messages.update(arr => [...arr, replyMsg]);
        this.mockMode.set(r.mockMode);
        this.sending.set(false);
        this.shouldScroll = true;
        this.saveHistory();
      },
      error: () => {
        const errorMsg: ChatMessage = {
          role: 'assistant',
          content: 'Désolé, je n\'ai pas pu te répondre. Réessaie dans un instant.',
          timestamp: Date.now()
        };
        this.messages.update(arr => [...arr, errorMsg]);
        this.sending.set(false);
        this.shouldScroll = true;
      }
    });
  }

  clearHistory(): void {
    if (!confirm('Effacer la conversation ?')) return;
    this.messages.set([]);
    try { localStorage.removeItem(this.storageKey()); } catch {}
  }

  /** HTML rendu pour une bulle assistant (avec markdown + suppression des balises [action]). */
  renderBubble(content: string): string {
    // retirer les "[action]" du texte affiche (on les transformera en chips dessous)
    const cleaned = content.replace(/\[(profile|skills-gap|jobs|my-apps|bookmarks|compare)\]/g, '').trim();
    return renderMarkdown(cleaned);
  }

  /** Extrait les actions [xxx] mentionnées dans la réponse. */
  extractActions(content: string): { key: string; route: string; label: string; icon: string }[] {
    const matches = content.matchAll(/\[(profile|skills-gap|jobs|my-apps|bookmarks|compare)\]/g);
    const seen = new Set<string>();
    const out: { key: string; route: string; label: string; icon: string }[] = [];
    for (const m of matches) {
      const k = m[1];
      if (seen.has(k)) continue;
      seen.add(k);
      const info = ACTION_MAP[k];
      if (info) out.push({ key: k, ...info });
    }
    return out;
  }

  goTo(route: string): void {
    this.router.navigateByUrl(route);
    this.open.set(false);
  }

  private loadHistory(): ChatMessage[] {
    try {
      const raw = localStorage.getItem(this.storageKey());
      return raw ? JSON.parse(raw) : [];
    } catch { return []; }
  }

  private saveHistory(): void {
    try {
      localStorage.setItem(this.storageKey(), JSON.stringify(this.messages().slice(-40)));
    } catch {}
  }
}
