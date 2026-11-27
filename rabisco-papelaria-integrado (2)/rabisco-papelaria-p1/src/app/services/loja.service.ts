import { Injectable, computed, signal, inject } from '@angular/core';
import { PRODUCTS, CATEGORIES } from '../dados/produtos';
import { Produto } from '../model/produto';
import { ApiService } from './api.service';

export function readStorage(key: string, fallback: any): any {
  try {
    return JSON.parse(localStorage.getItem(key) || 'null') ?? fallback;
  } catch {
    return fallback;
  }
}

@Injectable({ providedIn: 'root' })
export class LojaService {
  private readonly api = inject(ApiService);
  readonly produtos = signal<Produto[]>([]);
  readonly categorias = CATEGORIES;
  readonly cesta = signal<{ id: number; qty: number }[]>(this.carregarCesta());
  readonly aviso = signal('');
  readonly erroCatalogo = signal('');
  readonly usuario = signal<{ id?: number; name: string; email: string; admin?: boolean } | null>(
    readStorage('rabisco-session', null),
  );
  readonly token = signal<string | null>(readStorage('rabisco-token', null));
  readonly estaAutenticado = computed(() => !!this.token());
  readonly itens = computed(() =>
    this.cesta().flatMap((item) => {
      const product = this.produtos().find((p) => p.id === item.id);
      return product ? [{ ...item, product }] : [];
    }),
  );
  readonly quantidadeTotal = computed(() => this.cesta().reduce((s, x) => s + x.qty, 0));
  readonly total = computed(() => this.itens().reduce((s, x) => s + x.product.price * x.qty, 0));
  private timer?: ReturnType<typeof setTimeout>;

  constructor() {
    if (typeof window !== 'undefined') this.carregarProdutos();
    if (typeof window !== 'undefined' && this.token()) {
      this.api.minhaConta().subscribe({
        next: (usuario) => this.usuario.set(usuario),
        error: (error) => {
          if (error?.status === 401) this.sair();
        },
      });
    } else if (typeof window !== 'undefined' && this.usuario()) {
      // Descarta a sessão simulada da versão anterior do site, que não tinha token de servidor.
      this.usuario.set(null);
      localStorage.removeItem('rabisco-session');
    }
  }

  carregarProdutos() {
    this.erroCatalogo.set('');
    this.api.listarProdutos().subscribe({
      next: (produtos) => {
        this.produtos.set(produtos);
      },
      error: () => {
        this.produtos.set([]);
        this.erroCatalogo.set('Não foi possível carregar os produtos. Verifique a conexão e tente novamente.');
      },
    });
  }

  private carregarCesta() {
    const raw = readStorage('rabisco-cart', []);
    return Array.isArray(raw)
      ? raw.filter(
          (x) =>
            x &&
            Number.isInteger(x.id) && x.id > 0 &&
            Number.isInteger(x.qty) &&
            x.qty > 0 &&
            x.qty <= 99,
        )
      : [];
  }

  salvar() {
    try {
      localStorage.setItem('rabisco-cart', JSON.stringify(this.cesta()));
    } catch {
      this.avisar('Seu navegador não permitiu salvar a cesta.');
    }
  }

  adicionar(id: number, qty = 1) {
    if (!this.produtos().some((p) => p.id === id) || !Number.isInteger(qty) || qty < 1 || qty > 99) return;
    const old = this.cesta().find((x) => x.id === id);
    if (old && old.qty + qty > 99) {
      this.avisar('Limite de 99 unidades por produto.');
      return;
    }
    if (old) this.alterarQuantidade(id, old.qty + qty);
    else this.cesta.set([...this.cesta(), { id, qty }]);
    this.salvar();
    this.avisar('Produto adicionado à cesta.');
  }

  alterarQuantidade(id: number, n: number) {
    if (!Number.isInteger(n) || n < 1 || n > 99) return;
    this.cesta.update((a) => a.map((x) => (x.id === id ? { ...x, qty: n } : x)));
    this.salvar();
  }

  remover(id: number) {
    this.cesta.update((a) => a.filter((x) => x.id !== id));
    this.salvar();
    this.avisar('Produto removido da cesta.');
  }

  esvaziar() {
    this.cesta.set([]);
    this.salvar();
  }

  avisar(s: string) {
    this.aviso.set(s);
    clearTimeout(this.timer);
    this.timer = setTimeout(() => this.aviso.set(''), 4000);
  }

  entrar(u: { id?: number; name: string; email: string; admin?: boolean }, token: string) {
    this.usuario.set(u);
    this.token.set(token);
    try {
      localStorage.setItem('rabisco-session', JSON.stringify(u));
      localStorage.setItem('rabisco-token', JSON.stringify(token));
    } catch {
      this.avisar('Não foi possível manter a sessão neste navegador.');
    }
  }

  sair() {
    this.usuario.set(null);
    this.token.set(null);
    localStorage.removeItem('rabisco-session');
    localStorage.removeItem('rabisco-token');
    this.avisar('Você saiu da conta.');
  }
}
