import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ClienteService } from './cliente-service';
import { Cliente } from '../model/cliente';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

describe('ClienteService', () => {
  let service: ClienteService;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ClienteService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('consulta a lista na API', () => {
    service.listar().subscribe(lista => expect(lista).toEqual([]));
    const req = http.expectOne('http://localhost:8081/api/clientes');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
  it('aceita a resposta textual do cadastro', () => {
    const cliente = new Cliente();
    cliente.nome = 'Cliente de teste';
    service.gravar(cliente).subscribe(resposta => expect(resposta).toBe('Cliente gravado com sucesso! 1'));
    const req = http.expectOne('http://localhost:8081/api/cliente');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(cliente);
    expect(req.request.responseType).toBe('text');
    req.flush('Cliente gravado com sucesso! 1');
  });
  it('propaga falhas para a tela', () => {
    service.listar().subscribe({ error: erro => expect(erro.status).toBe(500) });
    http.expectOne('http://localhost:8081/api/clientes').flush('Falha', {status: 500, statusText: 'Erro'});
  });
});
