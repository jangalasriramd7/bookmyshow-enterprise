import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
@Component({
 selector: 'bms-root', standalone: true, imports: [RouterOutlet, RouterLink],
 template: `
  <header class="topbar">
   <a class="brand" routerLink="/movies"><span class="brand-mark">b</span> bookmyshow</a>
   <nav aria-label="Main navigation"><a routerLink="/movies">Movies</a>
    @if (auth.hasRole('ADMIN')) { <a routerLink="/admin">Admin</a> }</nav>
   <div class="account">
    @if (auth.authenticated()) { <span>{{ auth.username() }}</span><button class="ghost" (click)="auth.logout()">Sign out</button> }
    @else { <button class="ghost" (click)="auth.login()">Sign in</button> }
   </div>
  </header>
  <main><router-outlet /></main>
  <footer>BookMyShow Enterprise <span>Secure booking, one seat at a time.</span></footer>
 `
})
export class AppComponent { readonly auth = inject(AuthService); }
