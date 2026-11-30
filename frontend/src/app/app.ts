import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './auth';
@Component({selector:'app-root',imports:[RouterLink,RouterLinkActive,RouterOutlet],template:`
  <header><a class="brand" routerLink="/customers"><span class="brand-icon">C</span> Gestion des commandes <small>ENSET · GLSID</small></a>
  @if(auth.signedIn()){<nav aria-label="Navigation principale"><a routerLink="/customers" routerLinkActive="active">Clients</a><a routerLink="/inventory" routerLinkActive="active">Catalogue</a><a routerLink="/orders" routerLinkActive="active">Commandes</a><a routerLink="/analytics" routerLinkActive="active">Statistiques</a><button class="secondary" (click)="auth.logout()">Déconnexion</button></nav>}</header>
  <main><router-outlet /></main><footer>Systèmes distribués · CQRS & Event Sourcing · Wahiba MOUSSAOUI</footer>
`})
export class App { auth=inject(Auth); }
