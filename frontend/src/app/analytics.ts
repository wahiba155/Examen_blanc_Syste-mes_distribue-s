import { Component, DestroyRef, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer, switchMap, catchError, of } from 'rxjs';
import { Api, WindowStats, Feedback } from './api';
@Component({imports:[CommonModule],template:`
<div class="page-title"><div><p class="eyebrow">KAFKA STREAMS</p><h1>Statistiques en temps réel</h1><p class="muted">Commandes activées · Fenêtres fixes de 5 secondes · Actualisation toutes les 2 secondes.</p></div><span class="badge live">{{failed()?'Indisponible':'Suivi actif'}}</span></div>
@if(message()){<p class="notice error" role="alert">{{message()}}</p>}
@if(windows()[0];as latest){<div class="metrics"><section class="card"><p class="muted">Commandes · dernière fenêtre non vide</p><strong>{{latest.count}}</strong><small>{{latest.start|date:'HH:mm:ss'}} – {{latest.end|date:'HH:mm:ss'}}</small></section><section class="card"><p class="muted">Montant · dernière fenêtre non vide</p><strong>{{latest.total|number:'1.2-2'}} <span>MAD</span></strong><small>Une seule comptabilisation par commande</small></section></div>}
<section class="card table-wrap"><h2>Fenêtres de commandes</h2><p class="muted">Fenêtres [début, fin[, alignées sur l'horloge UTC. Les fenêtres vides ne sont pas émises ; la fenêtre courante reste provisoire. Les changements de statut ne sont pas recomptés.</p><table><thead><tr><th>Début</th><th>Fin (exclue)</th><th>Nombre de commandes</th><th>Montant total (MAD)</th></tr></thead><tbody>@for(w of windows();track w.start){<tr><td>{{w.start|date:'dd/MM/yyyy HH:mm:ss'}}</td><td>{{w.end|date:'HH:mm:ss'}}</td><td><strong>{{w.count}}</strong></td><td>{{w.total|number:'1.2-2'}}</td></tr>}@empty{<tr><td colspan="4">Aucune fenêtre disponible. Activez une commande pour produire une vente.</td></tr>}</tbody></table></section>`})
export class AnalyticsPage extends Feedback {
  private api=inject(Api);private destroy=inject(DestroyRef);windows=signal<WindowStats[]>([]);
  constructor(){super();timer(0,2000).pipe(switchMap(()=>this.api.get<WindowStats[]>('analytics/windows').pipe(catchError(e=>{this.error(e);return of(null);}))),takeUntilDestroyed(this.destroy)).subscribe(rows=>{if(rows!==null){this.windows.set(rows);this.failed.set(false);this.message.set('');}});}
}
