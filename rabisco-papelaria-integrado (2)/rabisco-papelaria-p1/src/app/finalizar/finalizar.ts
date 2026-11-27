import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { LojaService } from '../services/loja.service';
import { ApiService, mensagemErroApi } from '../services/api.service';

import { Icon } from '../compartilhado/icone';

const emailRules = [
  Validators.required,
  Validators.email,
  Validators.pattern(/^[^\s@]+@[^\s@]+\.[^\s@]+$/),
];

@Component({
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule, CurrencyPipe, Icon],
  templateUrl: './finalizar.html',
})
export class Finalizar {
  cdr = inject(ChangeDetectorRef);
  loja = inject(LojaService);
  api = inject(ApiService);
  router = inject(Router);
  fb = inject(FormBuilder);
  submitted = false;
  error = '';
  busy = false;
  form = this.fb.nonNullable.group({
    name: [this.loja.usuario()?.name || '', [Validators.required, Validators.pattern(/\S+\s+\S+/)]],
    email: [this.loja.usuario()?.email || '', emailRules],
    cep: ['', [Validators.required, Validators.pattern(/^\d{5}-?\d{3}$/)]],
    address: ['', [Validators.required, Validators.pattern(/\S.{3,}/)]],
    number: ['', [Validators.required, Validators.pattern(/^\d+[A-Za-z]?$/)]],
    city: ['', [Validators.required, Validators.pattern(/\S.{1,}/)]],
    state: ['', [Validators.required]],
    accept: [false, Validators.requiredTrue],
  });
  states = [
    'AC',
    'AL',
    'AP',
    'AM',
    'BA',
    'CE',
    'DF',
    'ES',
    'GO',
    'MA',
    'MT',
    'MS',
    'MG',
    'PA',
    'PB',
    'PR',
    'PE',
    'PI',
    'RJ',
    'RN',
    'RS',
    'RO',
    'RR',
    'SC',
    'SP',
    'SE',
    'TO',
  ];
  invalid(n: string) {
    const c = this.form.get(n);
    return !!c?.invalid && (c.touched || this.submitted);
  }
  finish() {
    if (!this.loja.estaAutenticado()) { this.router.navigate(['/login']); return; }
    this.submitted = true;
    this.error = '';
    this.form.markAllAsTouched();
    if (this.form.invalid || !this.loja.quantidadeTotal() || this.busy) return;

    const v = this.form.getRawValue();
    this.busy = true;
    this.api.criarPedido({
      name: v.name.trim(),
      email: v.email.trim().toLowerCase(),
      cep: v.cep,
      address: v.address.trim(),
      number: v.number.trim(),
      city: v.city.trim(),
      state: v.state,
      items: this.loja.itens().map((item) => ({ productId: item.id, quantity: item.qty })),
    }).subscribe({
      next: (order) => {
        try {
          sessionStorage.setItem('rabisco-order', JSON.stringify(order));
          this.loja.esvaziar();
          this.router.navigate(['/pedido']);
        } catch {
          this.error = 'O pedido foi registrado, mas não foi possível abrir a tela de confirmação. Guarde o número: ' + order.id;
        }
        this.busy = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        this.error = mensagemErroApi(error, 'Não foi possível registrar o pedido. Sua cesta foi mantida.');
        this.busy = false;
        this.cdr.markForCheck();
      },
    });
  }
}
