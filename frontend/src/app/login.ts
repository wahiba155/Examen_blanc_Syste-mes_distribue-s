import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from './auth';
import { Feedback } from './api';
@Component({imports:[FormsModule],template:`<section class="login card"><p class="eyebrow">ESPACE DE GESTION</p><h1>Connexion</h1><p class="muted">Clients, produits et commandes réunis dans une application distribuée.</p>
<form (ngSubmit)="submit()"><label>Identifiant<input name="username" [(ngModel)]="username" required autocomplete="username"></label><label>Mot de passe<input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password"></label><button [disabled]="busy()">{{busy()?'Connexion…':'Se connecter'}}</button></form>
@if(message()){<p class="notice error" role="alert">{{message()}}</p>}<p class="muted hint">Compte de démonstration : admin. Mot de passe généré à l'initialisation.</p></section>`})
export class LoginPage extends Feedback {
  private auth=inject(Auth); private router=inject(Router);
  username='admin'; password=''; busy=signal(false);
  submit(){ if(this.busy())return; this.busy.set(true); this.auth.login(this.username,this.password).subscribe({next:()=>{this.busy.set(false);this.password='';this.router.navigateByUrl('/customers');},error:e=>{this.busy.set(false);this.failed.set(true);this.message.set(e.status===401?'Identifiants incorrects.':'Service d’authentification indisponible.');}}); }
}
