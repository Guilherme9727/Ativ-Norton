import { Component, signal } from '@angular/core';
import { Cliente } from '../model/cliente';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ClienteService } from '../services/cliente-service';

@Component({
  imports: [CommonModule, FormsModule],
  selector: 'app-cadastro',
  styleUrl: './cadastro.css',
  templateUrl: './cadastro.html',
})
export class Cadastro {
  obj = new Cliente();
  mensagem = signal('');
  erro = signal(false);
  salvando = signal(false);
  constructor(private service: ClienteService) {}

  gravar(): void {
    if (this.salvando()) return;
    this.salvando.set(true);
    this.mensagem.set('');
    this.erro.set(false);
    this.service.gravar(this.obj).subscribe({
      next: resposta => {
        this.mensagem.set(resposta);
        this.obj = new Cliente();
        this.salvando.set(false);
      },
      error: () => {
        this.erro.set(true);
        this.mensagem.set('Não foi possível salvar o cliente. Verifique o backend e tente novamente.');
        this.salvando.set(false);
      }
    });
  }
}
