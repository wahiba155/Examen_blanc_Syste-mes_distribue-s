import { inject, Injectable, signal } from '@angular/core';
import { HttpClient, HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, tap, throwError } from 'rxjs';

@Injectable({providedIn:'root'})
export class Auth {
  private http=inject(HttpClient);
  private router=inject(Router);
  signedIn=signal(!!sessionStorage.getItem('orders-token'));
  token() { return sessionStorage.getItem('orders-token'); }
  login(username: string,password: string) {
    return this.http.post<{access_token:string}>('/api/auth/token',{username,password}).pipe(tap(result=>{sessionStorage.setItem('orders-token',result.access_token);this.signedIn.set(true);}));
  }
  logout() { sessionStorage.removeItem('orders-token'); this.signedIn.set(false); this.router.navigateByUrl('/login'); }
}
export const guard: CanActivateFn=()=>inject(Auth).signedIn() || inject(Router).createUrlTree(['/login']);
export const tokenInterceptor: HttpInterceptorFn=(request,next)=>{
  const auth=inject(Auth);
  const token=auth.token();
  const secured=request.url.startsWith('/api/') && !request.url.endsWith('/auth/token');
  return next(token && secured ? request.clone({setHeaders:{Authorization:'Bearer '+token}}) : request).pipe(catchError(error=>{
    if (error.status===401 && secured) auth.logout();
    return throwError(()=>error);
  }));
};
