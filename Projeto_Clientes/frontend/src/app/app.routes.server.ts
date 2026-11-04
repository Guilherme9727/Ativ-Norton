import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  { path: 'cesta', renderMode: RenderMode.Client },
  { path: 'detalhe', renderMode: RenderMode.Client },
  { path: 'resultado-busca', renderMode: RenderMode.Client },
  { path: 'clientes', renderMode: RenderMode.Client },
  {
    path: '**',
    renderMode: RenderMode.Prerender
  }
];
