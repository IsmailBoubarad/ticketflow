import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { OidcSecurityService } from 'angular-auth-oidc-client';
import { Api, Booking, EventItem } from './api';
import { Assistant } from './assistant';
import { httpMessage } from './shared/format';

@Component({
  selector: 'app-root',
  imports: [Assistant, DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private oidc = inject(OidcSecurityService);
  private api = inject(Api);
  auth = this.oidc.authenticated;
  events = signal<EventItem[]>([]);
  bookings = signal<Booking[]>([]);
  message = signal('');

  constructor() {
    this.api.events().subscribe({ next: e => this.events.set(e), error: e => this.message.set(httpMessage(e)) });
    effect(() => { if (this.auth().isAuthenticated) this.loadBookings(); });
  }

  login() { this.oidc.authorize(); }
  logout() { this.oidc.logoff().subscribe(); }

  book(event: EventItem) {
    this.api.book(event.id).subscribe({
      next: () => { this.message.set(`Réservation confirmée : ${event.title}`); this.loadBookings(); },
      error: e => this.message.set(httpMessage(e)),
    });
  }

  private loadBookings() {
    this.api.myBookings().subscribe({ next: b => this.bookings.set(b), error: e => this.message.set(httpMessage(e)) });
  }
}
