import { Component, inject, ChangeDetectorRef } from '@angular/core';

import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, Validators, AbstractControl } from '@angular/forms';
import { LojaService } from '../services/loja.service';
import { ApiService, mensagemErroApi } from '../services/api.service';

import { Icon } from '../compartilhado/icone';
import { validarCpf } from './cpf.validator';

const emailRules = [
  Validators.required,
  Validators.email,
  Validators.pattern(/^[^\s@]+@[^\s@]+\.[^\s@]+$/),
];
const matchPasswords = (c: AbstractControl) =>
  c.get('password')?.value === c.get('confirm')?.value ? null : { mismatch: true };

@Component({
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule, Icon],
  templateUrl: './conta.html',
})
export class Conta {
  cdr = inject(ChangeDetectorRef);
  route = inject(ActivatedRoute);
  router = inject(Router);
  loja = inject(LojaService);
  api = inject(ApiService);
  fb = inject(FormBuilder);
  mode = 'login';
  submitted = false;
  busy = false;
  error = '';
  success = false;
  recoveryRequested = false;
  recoveryMessage = '';
  showPassword = false;
  form = this.fb.nonNullable.group(
    { name: [''], cpf: [''], email: ['', emailRules], password: [''], confirm: [''], token: [''] },
    { validators: matchPasswords },
  );
  constructor() {
    this.route.data.subscribe((d) => {
      this.mode = d['mode'];
      this.form.reset();
      this.submitted = false;
      this.error = '';
      this.success = false;
      this.recoveryRequested = false;
      this.form.controls.token.clearValidators();
      this.form.controls.name.setValidators(
        this.mode === 'cadastro'
          ? [Validators.required, Validators.pattern(/\S+\s+\S+/), Validators.maxLength(80)]
          : [],
      );
      this.form.controls.cpf.setValidators(
        this.mode === 'cadastro' ? [Validators.required, validarCpf] : [],
      );
      this.form.controls.password.setValidators(
        this.mode === 'recuperar' ? [] : [Validators.required, Validators.minLength(8)],
      );
      this.form.controls.confirm.setValidators(
        this.mode === 'cadastro' ? [Validators.required] : [],
      );
      this.form.setValidators(this.mode === 'cadastro' ? matchPasswords : []);
      Object.values(this.form.controls).forEach((c) => c.updateValueAndValidity());
    });
  }
  formatarCpf(event: Event) {
    const input = event.target as HTMLInputElement;
    const texto = input.value;
    const posicao = input.selectionStart ?? texto.length;
    const numerosAntes = texto.slice(0, posicao).replace(/\D/g, '').length;
    const numeros = texto.replace(/\D/g, '').slice(0, 11);
    const formatado = numeros
      .replace(/^(\d{3})(\d)/, '$1.$2')
      .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
      .replace(/(\d{3})\.(\d{3})\.(\d{3})(\d)/, '$1.$2.$3-$4');
    this.form.controls.cpf.setValue(formatado);
    input.value = formatado;
    let cursor = 0;
    let contagem = 0;
    while (cursor < formatado.length && contagem < numerosAntes) {
      if (/\d/.test(formatado[cursor])) contagem++;
      cursor++;
    }
    input.setSelectionRange(cursor, cursor);
  }
  invalid(n: string) {
    const c = this.form.get(n);
    return !!c?.invalid && (c.touched || this.submitted);
  }
  submit() {
    this.submitted = true;
    this.error = '';
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    const email = v.email.trim().toLowerCase();

    if (this.mode === 'recuperar') {
      if (this.busy) return;
      this.busy = true;
      const request = this.recoveryRequested
        ? this.api.redefinirSenha(v.token.trim(), v.password)
        : this.api.solicitarRecuperacao(email);
      request.subscribe({
        next: (response) => {
          this.busy = false;
          if (this.recoveryRequested) { this.success = true; this.loja.sair(); }
          else {
            this.recoveryRequested = true;
            this.recoveryMessage = response.message;
            this.form.controls.token.setValidators([Validators.required]);
            this.form.controls.password.setValidators([Validators.required, Validators.minLength(8)]);
            this.form.controls.confirm.setValidators([Validators.required]);
            this.form.setValidators(matchPasswords);
            Object.values(this.form.controls).forEach(c => c.updateValueAndValidity());
            this.submitted = false;
          }
          this.cdr.markForCheck();
        },
        error: (error) => { this.error = mensagemErroApi(error, 'Não foi possível recuperar a senha.'); this.busy = false; this.cdr.markForCheck(); },
      });
      return;
    }

    this.busy = true;
    const request = this.mode === 'cadastro'
      ? this.api.cadastrar({
          name: v.name.trim(),
          cpf: v.cpf.replace(/\D/g, ''),
          email,
          password: v.password,
        })
      : this.api.entrar({ email, password: v.password });

    request.subscribe({
      next: (response) => {
        this.loja.entrar(response.user, response.token);
        this.loja.avisar(this.mode === 'cadastro' ? 'Cadastro realizado.' : 'Login realizado.');
        this.router.navigate(['/']);
        this.busy = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        this.error = mensagemErroApi(
          error,
          this.mode === 'cadastro'
            ? 'Não foi possível criar sua conta. Confira os dados e tente novamente.'
            : 'E-mail ou senha incorretos. Confira os dados e tente novamente.',
        );
        this.busy = false;
        this.cdr.markForCheck();
      },
    });
  }
}
