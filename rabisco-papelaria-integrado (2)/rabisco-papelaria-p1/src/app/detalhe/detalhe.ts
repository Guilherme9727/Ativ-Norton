import { Component, inject, OnInit, ChangeDetectorRef, effect, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { LojaService } from '../services/loja.service';
import { Produto } from '../model/produto';
import { Icon } from '../compartilhado/icone';
import { ProductCard } from '../compartilhado/cartao-produto';

@Component({
  standalone: true,
  imports: [RouterLink, CurrencyPipe, ProductCard, Icon],
  templateUrl: './detalhe.html',
})
export class Detalhe implements OnInit {
  cdr = inject(ChangeDetectorRef);
  loja = inject(LojaService);
  route = inject(ActivatedRoute);
  product?: Produto;
  qty = 1;
  private readonly productId = signal<number | null>(null);
  private readonly syncProduct = effect(() => {
    const id = this.productId();
    this.product = id === null ? undefined : this.loja.produtos().find((x) => x.id === id);
    this.cdr.markForCheck();
  });

  ngOnInit() {
    if (typeof window !== 'undefined') this.loja.carregarProdutos();
    this.route.paramMap.subscribe((p) => {
      this.productId.set(Number(p.get('id')));
      this.qty = 1;
      this.cdr.markForCheck();
    });
  }
  get related() {
    return this.loja.produtos().filter(
      (p) => p.category === this.product?.category && p.id !== this.product.id,
    );
  }
}
