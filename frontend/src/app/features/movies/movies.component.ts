import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, CurrencyPipe } from '@angular/common';
import { BmsApi, Movie, Show, Seat, Booking, Payment } from '../../core/bms-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
 selector: 'bms-movies', standalone: true, imports: [FormsModule, DatePipe, CurrencyPipe],
 template: `
 <section class="hero">
  <div><p class="eyebrow">THE BIG SCREEN IS CALLING</p><h1>Find your next<br><em>movie moment.</em></h1>
   <p class="hero-copy">Discover films, pick your seats, and make it a night to remember.</p></div>
  <div class="hero-orbit"><div class="ticket">✦<small>YOUR NEXT<br>BIG NIGHT</small></div></div>
 </section>
 <section class="content">
  <div class="section-heading"><div><p class="eyebrow">NOW SHOWING</p><h2>Movies you'll love</h2></div>
   <input aria-label="Search movies" placeholder="Search movies…" [(ngModel)]="query" (ngModelChange)="loadMovies()"></div>
  @if (error()) { <p class="notice error" role="alert">{{ error() }}</p> }
  <div class="movie-grid">
   @for (movie of movies(); track movie.id) {
    <article class="movie-card" [class.active]="selectedMovie()?.id === movie.id">
     <div class="poster" [style.backgroundImage]="movie.posterUrl ? 'linear-gradient(180deg, transparent, #101018), url(' + movie.posterUrl + ')' : ''">
      @if (!movie.posterUrl) { <span>{{ movie.title.slice(0,1) }}</span> }
      <small>{{ movie.certificate || 'U/A' }}</small>
     </div>
     <div class="movie-info"><div class="movie-meta">{{ movie.language }} · {{ movie.durationMinutes }} min</div>
      <h3>{{ movie.title }}</h3><p>{{ (movie.genres || []).join(' · ') }}</p>
      <button class="primary small" (click)="chooseMovie(movie)">View shows</button></div>
    </article>
   } @empty { <p class="muted">No movies found. Try another search.</p> }
  </div>
 </section>
 @if (selectedMovie()) {
  <section class="content booking-panel">
   <div class="section-heading"><div><p class="eyebrow">PICK YOUR SHOW</p><h2>{{ selectedMovie()!.title }}</h2></div>
    <div class="filters"><input aria-label="City" [(ngModel)]="city" placeholder="City">
     <input aria-label="Show date" type="date" [(ngModel)]="date" (change)="loadShows()"></div>
   </div>
   <div class="show-list">
    @for (show of shows(); track show.id) {
     <button class="show-chip" [class.active]="selectedShow()?.id === show.id" (click)="chooseShow(show)">
      <strong>{{ show.startsAt | date:'h:mm a' }}</strong><span>{{ show.theatreName }}</span>
      <small>{{ show.format }} · {{ show.basePrice | currency:'INR' }}</small>
     </button>
    } @empty { <p class="muted">No shows for this city and date.</p> }
   </div>
  </section>
 }
 @if (selectedShow()) {
  <section class="content booking-panel">
   <div class="section-heading"><div><p class="eyebrow">YOUR SEATS</p><h2>Choose where to sit</h2></div>
    <span class="screen-label">SCREEN THIS WAY ↑</span></div>
   <div class="seat-map">
    @for (seat of seats(); track seat.seatId) {
     <button class="seat" [class.chosen]="selectedSeats().has(seat.seatId)"
      [class.unavailable]="seat.status !== 'AVAILABLE'" [disabled]="seat.status !== 'AVAILABLE'"
      [attr.aria-label]="'Seat ' + seat.seatId + ', ' + seat.status"
      [attr.aria-pressed]="selectedSeats().has(seat.seatId)" (click)="toggleSeat(seat.seatId)">{{ seat.seatId }}</button>
    }
   </div>
   <div class="seat-legend"><span><i></i> Available</span><span><i class="chosen-dot"></i> Selected</span><span><i class="taken-dot"></i> Unavailable</span></div>
   <div class="checkout-bar"><div><small>{{ selectedSeats().size }} seat(s) selected</small><strong>{{ selectedSeats().size * selectedShow()!.basePrice | currency:'INR' }}</strong></div>
    <button class="primary" [disabled]="!selectedSeats().size || busy()" (click)="checkout()">{{ busy() ? 'Processing…' : 'Continue to payment' }}</button>
   </div>
   @if (message()) { <p class="notice" role="status">{{ message() }}</p> }
  </section>
 }
 @if (payment()) {
  <section class="content receipt">
   <p class="eyebrow">CHECKOUT STARTED</p><h2>You're almost there.</h2>
   <p>Booking <code>{{ payment()!.bookingId }}</code></p><p>Payment status: <strong>{{ payment()!.status }}</strong></p>
   <p class="muted">This demo uses the STUB payment provider. A real payment confirmation requires the provider's signed webhook.</p>
  </section>
 }
 `,
})
export class MoviesComponent {
 private readonly api = inject(BmsApi); private readonly auth = inject(AuthService);
 readonly movies = signal<Movie[]>([]); readonly shows = signal<Show[]>([]); readonly seats = signal<Seat[]>([]);
 readonly selectedMovie = signal<Movie|null>(null); readonly selectedShow = signal<Show|null>(null);
 readonly selectedSeats = signal<Set<number>>(new Set()); readonly error = signal(''); readonly message = signal('');
 readonly busy = signal(false); readonly payment = signal<Payment|null>(null);
 query = ''; city = 'Bengaluru'; date = new Date().toISOString().slice(0,10);
 constructor() { this.loadMovies(); }
 loadMovies(): void { this.api.movies(this.query).subscribe({ next: v => this.movies.set(v), error: () => this.error.set('Catalog is unavailable. Please try again.') }); }
 chooseMovie(movie: Movie): void { this.selectedMovie.set(movie); this.selectedShow.set(null); this.seats.set([]); this.loadShows(); }
 loadShows(): void {
  const movie = this.selectedMovie(); if (!movie) return;
  this.api.shows(movie.id, this.city, this.date).subscribe({ next: v => this.shows.set(v), error: () => this.error.set('Could not load showtimes.') });
 }
 chooseShow(show: Show): void {
  this.selectedShow.set(show); this.selectedSeats.set(new Set()); this.payment.set(null);
  this.api.seats(show.id).subscribe({ next: v => this.seats.set(v), error: () => this.message.set('Seat map is not available yet. Ask an admin to initialise inventory for this show.') });
 }
 toggleSeat(id: number): void { this.selectedSeats.update(old => { const next = new Set(old); next.has(id) ? next.delete(id) : next.add(id); return next; }); }
 async checkout(): Promise<void> {
  if (!this.auth.authenticated()) { await this.auth.login(); return; }
  const show = this.selectedShow(); if (!show) return;
  this.busy.set(true); this.message.set('');
  this.api.createBooking(show.id, [...this.selectedSeats()].sort((a,b)=>a-b), this.selectedSeats().size * show.basePrice).subscribe({
   next: booking => this.api.pay(booking).subscribe({
    next: payment => { this.payment.set(payment); this.message.set('Payment request accepted.'); this.busy.set(false); },
    error: () => { this.message.set('Booking created, but payment could not be started. Please contact support with the booking ID.'); this.busy.set(false); }
   }),
   error: e => { this.message.set(e.status === 409 ? 'A selected seat was just taken. Refresh the seat map.' : 'Booking could not be created. Please retry.'); this.busy.set(false); }
  });
 }
}
