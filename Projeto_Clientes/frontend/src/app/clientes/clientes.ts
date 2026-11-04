import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ClienteService, ClienteResumo } from '../services/cliente-service';

@Component({
  selector: 'app-clientes',
  imports: [CommonModule],
  templateUrl: './clientes.html',
  styleUrl: './clientes.css'
})
export class Clientes implements OnInit {
  lista = signal<ClienteResumo[]>([]);
  carregando = signal(false);
  mensagem = signal('');

  constructor(private service: ClienteService) {}
  ngOnInit(): void { this.carregar(); }

  carregar(): void {
    if (this.carregando()) return;
    this.carregando.set(true);
    this.mensagem.set('');
    this.service.listar().subscribe({
      next: dados => {
        this.lista.set(dados);
        this.carregando.set(false);
      },
      error: () => {
        this.lista.set([]);
        this.mensagem.set('Não foi possível carregar os clientes. Verifique o backend e tente novamente.');
        this.carregando.set(false);
      }
    });
  }
}
