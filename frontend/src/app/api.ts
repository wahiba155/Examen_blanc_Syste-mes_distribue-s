import { inject, Injectable, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { timer, switchMap, take } from 'rxjs';

export interface Customer { id: string; name: string; address: string; email: string; phone: string; }
export interface Category { id: string; name: string; description: string; }
export type ProductStatus = 'AVAILABLE'|'OUT_OF_STOCK'|'IN_PRODUCTION'|'ABANDONED';
export interface Product { id: string; name: string; price: number; stockQuantity: number; status: ProductStatus; categoryId: string; }
export type OrderStatus = 'CREATED'|'ACTIVATED'|'ABANDONED'|'PREPARING'|'SHIPPED'|'DELIVERED';
export interface OrderItem { id: string; productId: string; quantity: number; unitPrice: number; discount: number; }
export interface Order { id: string; customerId: string; orderDate: string; deliveryDate: string; deliveryAddress: string; status: OrderStatus; items: OrderItem[]; total: number; }
export interface WindowStats { start: number; end: number; count: number; total: number; }
export const labels: Record<string,string> = {AVAILABLE:'Disponible', OUT_OF_STOCK:'Rupture de stock', IN_PRODUCTION:'En production', ABANDONED:'Abandonné', CREATED:'Créée', ACTIVATED:'Activée', PREPARING:'En préparation', SHIPPED:'Expédiée', DELIVERED:'Livrée'};

@Injectable({providedIn:'root'})
export class Api {
  private http=inject(HttpClient);
  get<T>(path: string) { return this.http.get<T>('/api/'+path); }
  post<T= {id:string}>(path: string, data: unknown) { return this.http.post<T>('/api/'+path,data); }
  put(path: string, data: unknown) { return this.http.put<{id:string}>('/api/'+path,data); }
  refresh<T>(path: string) { return timer(100,400).pipe(take(5),switchMap(()=>this.get<T>(path))); }
}

export class Feedback {
  message=signal('');
  failed=signal(false);
  ok(text='Enregistré. La projection de lecture se met à jour.') { this.failed.set(false); this.message.set(text); }
  error(error: HttpErrorResponse) { this.failed.set(true); this.message.set(typeof error.error?.message==='string' ? error.error.message : error.status===0 ? 'La Gateway est inaccessible.' : 'Requête refusée. Vérifiez les données et la disponibilité des services.'); }
}
