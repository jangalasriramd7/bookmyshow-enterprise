import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BmsApi } from '../../core/bms-api.service';
@Component({
 selector: 'bms-admin', standalone: true, imports: [FormsModule],
 template: `
 <section class="content admin-page">
  <p class="eyebrow">CONTROL ROOM</p><h1>Catalog administration</h1>
  <p class="muted">Publish movies and shows. Changes flow through the catalog outbox into the discovery read model.</p>
  <div class="admin-grid">
   <form class="admin-card" (ngSubmit)="publishMovie()">
    <h2>Publish a movie</h2>
    <label>Title<input name="title" [(ngModel)]="movie.title" required></label>
    <label>Language<input name="language" [(ngModel)]="movie.language" required></label>
    <label>Duration (minutes)<input name="duration" type="number" min="1" max="600" [(ngModel)]="movie.durationMinutes" required></label>
    <label>Genres (comma separated)<input name="genres" [(ngModel)]="movie.genres" required></label>
    <label>Certificate<input name="certificate" [(ngModel)]="movie.certificate"></label>
    <label>Poster URL<input name="poster" type="url" [(ngModel)]="movie.posterUrl"></label>
    <label>Release date<input name="releaseDate" type="date" [(ngModel)]="movie.releaseDate"></label>
    <label>Synopsis<textarea name="synopsis" [(ngModel)]="movie.synopsis"></textarea></label>
    <button class="primary" [disabled]="busy()">Publish movie</button>
   </form>
   <form class="admin-card" (ngSubmit)="publishShow()">
    <h2>Publish a show</h2>
    <label>Movie UUID<input name="movieId" [(ngModel)]="show.movieId" required></label>
    <label>Theatre ID<input name="theatreId" [(ngModel)]="show.theatreId" required></label>
    <label>Theatre name<input name="theatreName" [(ngModel)]="show.theatreName" required></label>
    <label>City<input name="city" [(ngModel)]="show.city" required></label>
    <label>Screen<input name="screen" [(ngModel)]="show.screenName" required></label>
    <label>Starts at (ISO timestamp)<input name="startsAt" [(ngModel)]="show.startsAt" placeholder="2026-12-05T18:30:00Z" required></label>
    <label>Ends at (ISO timestamp)<input name="endsAt" [(ngModel)]="show.endsAt" placeholder="2026-12-05T21:00:00Z" required></label>
    <label>Format<input name="format" [(ngModel)]="show.format" required></label>
    <label>Language<input name="showLanguage" [(ngModel)]="show.language" required></label>
    <label>Base price (INR)<input name="basePrice" type="number" min="0" step="0.01" [(ngModel)]="show.basePrice" required></label>
    <button class="primary" [disabled]="busy()">Publish show</button>
   </form>
   <form class="admin-card" (ngSubmit)="seedInventory()">
    <h2>Initialise seat inventory</h2>
    <p class="muted">Use the exact show UUID returned by catalog discovery.</p>
    <label>Show UUID<input name="inventoryShowId" [(ngModel)]="inventory.showId" required></label>
    <label>Seat IDs (comma separated)<input name="seatIds" [(ngModel)]="inventory.seatIds" placeholder="1,2,3,4,5,6" required></label>
    <button class="primary" [disabled]="busy()">Create seats</button>
   </form>
  </div>
  @if (feedback()) { <p class="notice" role="status">{{ feedback() }}</p> }
 </section>
 `
})
export class AdminComponent {
 private readonly api = inject(BmsApi); readonly busy = signal(false); readonly feedback = signal('');
 movie = { title:'', language:'English', durationMinutes:120, genres:'Drama', certificate:'U/A', posterUrl:'', releaseDate:'', synopsis:'' };
 show = { movieId:'', theatreId:'', theatreName:'', city:'Bengaluru', screenName:'Screen 1', startsAt:'', endsAt:'', format:'2D', language:'English', basePrice:250 };
 inventory = { showId:'', seatIds:'1,2,3,4,5,6,7,8,9,10' };
 publishMovie(): void {
  this.busy.set(true);
  this.api.publishMovie({...this.movie, genres:this.movie.genres.split(',').map(v=>v.trim()).filter(Boolean)}).subscribe({
   next: result => { this.feedback.set(`Movie accepted. Movie UUID: ${result.id}. It will appear after the catalog projection catches up.`); this.busy.set(false); },
   error: e => { this.feedback.set(`Movie publish failed (${e.status}). Check the fields and try again.`); this.busy.set(false); }
  });
 }
 publishShow(): void {
  this.busy.set(true);
  this.api.publishShow({...this.show, basePrice:Number(this.show.basePrice)}).subscribe({
   next: result => { this.feedback.set(`Show accepted. Show UUID: ${result.id}. Initialise inventory with this UUID.`); this.busy.set(false); },
   error: e => { this.feedback.set(`Show publish failed (${e.status}). Check the movie UUID and timestamps.`); this.busy.set(false); }
  });
 }
 seedInventory(): void {
  const ids = this.inventory.seatIds.split(',').map(v=>Number(v.trim())).filter(Number.isInteger);
  this.busy.set(true);
  this.api.seedSeats(this.inventory.showId, ids).subscribe({
   next: () => { this.feedback.set(`Inventory initialised for ${ids.length} seat IDs.`); this.busy.set(false); },
   error: e => { this.feedback.set(`Inventory setup failed (${e.status}).`); this.busy.set(false); }
  });
 }
}
