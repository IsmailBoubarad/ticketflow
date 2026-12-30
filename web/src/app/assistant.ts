import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from './api';
import { httpMessage } from './shared/format';

interface Line { from: 'me' | 'bot'; text: string; }

/**
 * Panneau de chat de l'assistant. Règles de sécurité côté front :
 * - le texte du modèle est affiché avec {{ }} (échappé), JAMAIS avec [innerHTML] : une réponse peut contenir du HTML ;
 * - aucun secret ici : le jeton est ajouté par l'intercepteur, la clé du fournisseur reste sur le serveur.
 */
@Component({
  selector: 'app-assistant',
  imports: [FormsModule],
  template: `
    <button class="fab" (click)="open.set(!open())" aria-label="Assistant TicketFlow">{{ open() ? '×' : 'IA' }}</button>
    @if (open()) {
      <section class="panel card" aria-label="Assistant">
        <header>
          <b>Assistant TicketFlow</b>
          <button class="link" (click)="reset()">Effacer</button>
        </header>
        <div class="log" aria-live="polite">
          @if (lines().length === 0) {
            <p class="hint">Posez une question : « Quels concerts ce mois-ci ? », « Où en sont mes réservations ? »</p>
          }
          @for (l of lines(); track $index) { <p class="line" [class.me]="l.from === 'me'">{{ l.text }}</p> }
          @if (busy()) { <p class="line hint">Réflexion en cours…</p> }
        </div>
        <form (ngSubmit)="send()">
          <input name="q" [(ngModel)]="draft" maxlength="500" placeholder="Votre question" aria-label="Votre question"
                 autocomplete="off" [disabled]="busy()" />
          <button class="btn" [disabled]="busy() || !draft().trim()">Envoyer</button>
        </form>
        <small class="hint">Réponses générées par une IA : vérifiez avant de réserver.</small>
      </section>
    }`,
  styles: `
    .fab { position: fixed; right: 20px; bottom: 20px; width: 52px; height: 52px; border-radius: 50%; border: 0;
           cursor: pointer; background: var(--violet-700); color: #fff; font-weight: 800; font-size: 1rem;
           box-shadow: var(--shadow); z-index: 40; }
    .fab:hover { background: var(--violet-900); }
    .panel { position: fixed; right: 20px; bottom: 84px; width: 360px; max-width: calc(100vw - 40px);
             display: grid; gap: .6rem; padding: 1rem; z-index: 40; }
    header { display: flex; justify-content: space-between; align-items: center; }
    .link { background: none; border: 0; color: var(--violet-700); font-weight: 700; cursor: pointer; font-size: .8rem; }
    .log { max-height: 320px; overflow: auto; display: grid; gap: .4rem; }
    .line { margin: 0; padding: .5rem .7rem; border-radius: 10px; background: var(--violet-50); white-space: pre-wrap;
            overflow-wrap: anywhere; }
    .line.me { background: var(--violet-100); justify-self: end; }
    .hint { color: var(--muted); font-size: .85rem; margin: 0; }
    form { display: flex; gap: .5rem; }
    form input { flex: 1; min-width: 0; }
  `,
})
export class Assistant {
  private api = inject(Api);
  open = signal(false);
  busy = signal(false);
  lines = signal<Line[]>([]);
  draft = signal('');

  send() {
    const text = this.draft().trim();
    if (!text || this.busy()) return;
    this.add('me', text);
    this.draft.set('');
    this.busy.set(true);
    this.api.ask(text).subscribe({
      next: r => { this.add('bot', r.answer); this.busy.set(false); },
      error: e => { this.add('bot', httpMessage(e)); this.busy.set(false); },
    });
  }

  /** Efface l'affichage ET la mémoire côté serveur. */
  reset() {
    this.api.forgetConversation().subscribe({ error: e => this.add('bot', httpMessage(e)) });
    this.lines.set([]);
  }

  private add(from: Line['from'], text: string) {
    this.lines.update(l => [...l, { from, text }]);
  }
}
