import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Produto } from '../model/produto';

export interface UsuarioApi {
  id: number;
  name: string;
  email: string;
  admin: boolean;
}

export interface AuthResponse {
  token: string;
  user: UsuarioApi;
}

export interface PedidoRequest {
  name: string;
  email: string;
  cep: string;
  address: string;
  number: string;
  city: string;
  state: string;
  items: { productId: number; quantity: number }[];
}

export interface PedidoResponse {
  id: string;
  name: string;
  lines: { id: number; qty: number; product: { id: number; name: string; price: number } }[];
  total: number;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api';

  listarProdutos(): Observable<Produto[]> {
    return this.http.get<Produto[]>(`${this.baseUrl}/produtos`);
  }

  cadastrar(dados: { name: string; cpf: string; email: string; password: string }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/register`, dados);
  }

  entrar(dados: { email: string; password: string }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, dados);
  }

  solicitarRecuperacao(email: string) {
    return this.http.post<{message: string}>(`${this.baseUrl}/auth/forgot-password`, { email });
  }
  redefinirSenha(token: string, password: string) {
    return this.http.post<{message: string}>(`${this.baseUrl}/auth/reset-password`, { token, password });
  }

  minhaConta(): Observable<UsuarioApi> {
    return this.http.get<UsuarioApi>(`${this.baseUrl}/auth/me`);
  }

  criarPedido(dados: PedidoRequest): Observable<PedidoResponse> {
    return this.http.post<PedidoResponse>(`${this.baseUrl}/pedidos`, dados);
  }
}

export function mensagemErroApi(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const message = error.error?.message;
    if (typeof message === 'string' && message.trim()) return message;
    if (error.status === 0) return 'Não foi possível conectar ao backend. Confira se a API e o MySQL estão em execução.';
    if (error.status >= 500) return 'O servidor encontrou um problema ao processar a solicitação.';
  }
  return fallback;
}
