import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { APP } from './app.settings';

export interface EventItem {
  id: number;
  title: string;
  venue: string;
  startsAt: string;
  price: number;
  description: string;
}

export interface Booking {
  id: number;
  eventTitle: string;
  quantity: number;
  totalPrice: number;
  status: string;
}

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private ai = `${APP.gateway}/ai-assistant-service/api/assistant`;
  private bookingsUrl = `${APP.gateway}/booking-service/api/bookings`;

  events() { return this.http.get<EventItem[]>(`${APP.gateway}/event-service/api/events`); }
  myBookings() { return this.http.get<Booking[]>(this.bookingsUrl); }
  book(eventId: number) { return this.http.post<Booking>(this.bookingsUrl, { eventId, customerId: 1, quantity: 1 }); }

  /** Le jeton est ajouté par l'intercepteur ; la mémoire de conversation est côté serveur, par utilisateur. */
  ask(message: string) { return this.http.post<{ answer: string }>(`${this.ai}/chat`, { message }); }
  forgetConversation() { return this.http.delete<void>(`${this.ai}/conversation`); }
}
