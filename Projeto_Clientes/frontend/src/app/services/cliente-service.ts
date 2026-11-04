import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Cliente } from '../model/cliente';

export type ClienteResumo = Omit<Cliente, 'senha'>;

@Injectable({ providedIn: 'root' })
export class ClienteService {
  private readonly api = 'http://localhost:8081/api';
  constructor(private http: HttpClient) {}

  listar(): Observable<ClienteResumo[]> {
    return this.http.get<ClienteResumo[]>(`${this.api}/clientes`);
  }

  gravar(cliente: Cliente): Observable<string> {
    // O controller da aula devolve texto, não JSON.
    return this.http.post(`${this.api}/cliente`, cliente, { responseType: 'text' });
  }
}
