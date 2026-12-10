import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Movie { id: string; title: string; synopsis: string; language: string; durationMinutes: number;
  genres: string[]; certificate: string; posterUrl: string; status: string; }
export interface Show { id: string; movieId: string; theatreName: string; city: string; screenName: string;
  startsAt: string; format: string; language: string; basePrice: number; }
export interface Seat { seatId: number; status: 'AVAILABLE'|'HELD'|'BOOKED'; expiresAt: string|null; }
export interface Booking { bookingId: string; status: string; holdId: string; seatIds: number[]; totalAmount: number; currency: string; }
export interface CommandResult { id: string; status: string; message: string; }
export interface Payment { paymentId: string; bookingId: string; status: string; amount: number; currency: string; }
@Injectable({ providedIn: 'root' })
export class BmsApi {
  private readonly http = inject(HttpClient);
  movies(q = ''): Observable<Movie[]> { return this.http.get<Movie[]>('/api/v1/catalog/movies', { params: q ? { q } : {} }); }
  shows(movieId: string, city: string, date: string): Observable<Show[]> {
    return this.http.get<Show[]>(`/api/v1/catalog/movies/${movieId}/shows`, { params: { city, date } });
  }
  seats(showId: string): Observable<Seat[]> { return this.http.get<Seat[]>(`/api/v1/inventory/shows/${showId}`); }
  createBooking(showId: string, seatIds: number[], amount: number): Observable<Booking> {
    return this.http.post<Booking>('/api/v1/bookings', { showId, seatIds, totalAmount: amount, currency: 'INR' });
  }
  pay(booking: Booking): Observable<Payment> {
    return this.http.post<Payment>('/api/v1/payments', {
      bookingId: booking.bookingId, amount: booking.totalAmount, currency: booking.currency, provider: 'STUB'
    }, { headers: { 'Idempotency-Key': crypto.randomUUID() } });
  }
  publishMovie(movie: Record<string, unknown>): Observable<CommandResult> { return this.http.post<CommandResult>('/api/v1/admin/catalog/movies', movie); }
  publishShow(show: Record<string, unknown>): Observable<CommandResult> { return this.http.post<CommandResult>('/api/v1/admin/catalog/shows', show); }
  seedSeats(showId: string, seatIds: number[]): Observable<unknown> {
    return this.http.post(`/api/v1/inventory/shows/${showId}/seats`, { seatIds });
  }
}
