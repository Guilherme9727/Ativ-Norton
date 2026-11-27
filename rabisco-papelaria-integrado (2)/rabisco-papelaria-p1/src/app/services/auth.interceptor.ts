import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (typeof localStorage === 'undefined') return next(request);

  try {
    const token = JSON.parse(localStorage.getItem('rabisco-token') || 'null') as string | null;
    if (token && request.url.startsWith('/api/')) {
      request = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
    }
  } catch {
    // Um token local inválido não deve impedir chamadas públicas à API.
  }
  return next(request);
};
