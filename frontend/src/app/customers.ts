import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, Customer, Feedback } from './api';
@Component({imports:[FormsModule],template:`
<div class="page-title"><div><p class="eyebrow">CUSTOMER SERVICE</p><h1>Clients</h1><p class="muted">Gérer les coordonnées de vos clients.</p></div><button class="secondary" (click)="load()">Actualiser</button></div>
@if(message()){<p class="notice" [class.error]="failed()" role="status">{{message()}}</p>}
<div class="split"><section class="card"><h2>{{editing?'Modifier le client':'Nouveau client'}}</h2><form #form="ngForm" (ngSubmit)="save()">
<label>Nom<input name="name" [(ngModel)]="draft.name" required></label><label>Adresse<input name="address" [(ngModel)]="draft.address" required></label><label>Email<input name="email" type="email" [(ngModel)]="draft.email" required email></label><label>Téléphone<input name="phone" [(ngModel)]="draft.phone" required></label><div class="actions"><button [disabled]="form.invalid || busy()">Enregistrer</button>@if(editing){<button type="button" class="secondary" (click)="reset()">Annuler</button>}</div></form></section>
<section class="card table-wrap"><h2>Liste des clients <span class="counter">{{rows().length}}</span></h2><table><thead><tr><th>Nom / adresse</th><th>Contact</th><th></th></tr></thead><tbody>@for(c of rows();track c.id){<tr><td><strong>{{c.name}}</strong><small>{{c.address}}</small></td><td>{{c.email}}<small>{{c.phone}}</small></td><td><button class="secondary" (click)="edit(c)">Modifier</button></td></tr>}@empty{<tr><td colspan="3">Aucun client.</td></tr>}</tbody></table></section></div>`})
export class CustomersPage extends Feedback {
  private api=inject(Api); rows=signal<Customer[]>([]); busy=signal(false); editing=''; draft={name:'',address:'',email:'',phone:''};
  constructor(){super();this.load();}
  load(){this.api.get<Customer[]>('customers').subscribe({next:r=>this.rows.set(r),error:e=>this.error(e)});}
  edit(c:Customer){this.editing=c.id;this.draft={name:c.name,address:c.address,email:c.email,phone:c.phone};}
  reset(){this.editing='';this.draft={name:'',address:'',email:'',phone:''};}
  save(){this.busy.set(true);const request=this.editing?this.api.put('customers/'+this.editing,this.draft):this.api.post('customers',this.draft);request.subscribe({next:()=>{this.busy.set(false);this.reset();this.ok();this.api.refresh<Customer[]>('customers').subscribe(r=>this.rows.set(r));},error:e=>{this.busy.set(false);this.error(e);}});}
}
