import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { LojaService } from '../services/loja.service';
import { mensagemErroApi } from '../services/api.service';
import { Produto } from '../model/produto';
interface Perfil { id:number; name:string; email:string; cpf:string; admin:boolean; }
interface Pedido { code:number; id:string; customerId:number|null; name:string; email:string; cep:string; address:string; number:string; city:string; state:string; date:string; total:number; lines:{id:number;qty:number;product:{id:number;name:string;price:number}}[]; }
@Component({standalone:true,imports:[FormsModule,CurrencyPipe,DatePipe,RouterLink],templateUrl:'./gestao.html'})
export class Gestao {
 loja=inject(LojaService); http=inject(HttpClient); router=inject(Router);
 tab='conta'; busy=signal(false); message=signal(''); error=signal('');
 perfil=signal<Perfil|null>(null); clientes=signal<Perfil[]>([]); pedidos=signal<Pedido[]>([]); produtos=signal<Produto[]>([]);
 editCliente:Perfil|null=null; editProduto:Produto|null=null; editPedido:Pedido|null=null;
 novoCliente=false; senhaCliente=''; novoProduto=false; precoReais=0; specs=''; currentPassword=''; password=''; confirmPassword='';
 estados=['AC','AL','AP','AM','BA','CE','DF','ES','GO','MA','MT','MS','MG','PA','PB','PR','PE','PI','RJ','RN','RS','RO','RR','SC','SP','SE','TO'];
 categorias=['Escrita','Cores & criação','Essenciais','Organização'];
 constructor(){
  if(this.loja.usuario()?.id) this.acao(this.http.get<Perfil>('/api/clientes/'+this.loja.usuario()!.id),p=>{this.perfil.set(p);});
 }
 acao<T>(req:Observable<T>,ok:(data:T)=>void){
  if(this.busy())return;this.busy.set(true);this.error.set('');this.message.set('');
  req.subscribe({next:d=>{this.busy.set(false);ok(d);},error:e=>{this.busy.set(false);this.error.set(mensagemErroApi(e,'Não foi possível concluir a operação.'));}});
 }
 abrir(tab:string){this.tab=tab;this.editCliente=null;this.editProduto=null;this.editPedido=null;this.message.set('');this.error.set('');
  if(tab==='pedidos')this.acao(this.http.get<Pedido[]>('/api/pedidos'),d=>this.pedidos.set(d));
  if(tab==='produtos')this.acao(this.http.get<Produto[]>('/api/produtos'),d=>this.produtos.set(d));
  if(tab==='clientes')this.acao(this.http.get<Perfil[]>('/api/clientes'),d=>this.clientes.set(d));
 }
 editarCliente(c:Perfil){this.novoCliente=false;this.editCliente={...c};}
 novoCadastro(){this.novoCliente=true;this.senhaCliente='';this.editCliente={id:0,name:'',email:'',cpf:'',admin:false};}
 salvarCliente(){const c=this.editCliente;if(!c)return;
  const req=this.novoCliente?this.http.post<Perfil>('/api/clientes',{...c,password:this.senhaCliente}):this.http.put<Perfil>('/api/clientes/'+c.id,c);
  this.acao(req,d=>{
   this.editCliente=null;
   if(d.id===this.loja.usuario()?.id){this.loja.sair();this.router.navigate(['/login']);}
   else{this.clientes.update(xs=>[...xs.filter(x=>x.id!==d.id),d]);this.message.set('Cadastro atualizado.');}
  });
 }
 excluirCliente(c:Perfil){if(!window.confirm('Excluir a conta de '+c.name+'? O acesso será desativado e o histórico de compras preservado.'))return;
  this.acao(this.http.delete('/api/clientes/'+c.id),()=>{if(c.id===this.loja.usuario()?.id){this.loja.sair();this.router.navigate(['/']);}else{this.clientes.update(xs=>xs.filter(x=>x.id!==c.id));this.message.set('Conta excluída.');}});
 }
 trocarSenha(){if(this.password!==this.confirmPassword){this.error.set('As senhas precisam ser iguais.');return;}
  this.acao(this.http.patch('/api/clientes/'+this.perfil()!.id+'/senha',{currentPassword:this.currentPassword,password:this.password}),()=>{this.currentPassword='';this.password='';this.confirmPassword='';this.loja.sair();this.router.navigate(['/login']);});
 }
 produto(p?:Produto){this.novoProduto=!p;this.editProduto=p?structuredClone(p):{id:Math.max(0,...this.produtos().map(x=>x.id))+1,name:'',brand:'',category:'Escrita',price:100,description:'',color:'',specifications:[],stock:0};this.precoReais=this.editProduto.price/100;this.specs=this.editProduto.specifications.map(x=>x.label+': '+x.value).join('\n');}
 salvarProduto(){const p=this.editProduto;if(!p)return;
  p.price=Math.round(this.precoReais*100);
  p.specifications=this.specs.split('\n').filter(x=>x.trim()).map(x=>{const i=x.indexOf(':');return {label:i<0?'Detalhe':x.slice(0,i).trim(),value:(i<0?x:x.slice(i+1)).trim()};});
  const req=this.novoProduto?this.http.post<Produto>('/api/produtos',p):this.http.put<Produto>('/api/produtos/'+p.id,p);
  this.acao(req,d=>{this.produtos.update(xs=>[...xs.filter(x=>x.id!==d.id),d].sort((a,b)=>a.id-b.id));this.editProduto=null;this.loja.carregarProdutos();this.message.set('Produto salvo.');});
 }
 excluirProduto(p:Produto){if(!window.confirm('Excluir '+p.name+'?'))return;this.acao(this.http.delete('/api/produtos/'+p.id),()=>{this.produtos.update(xs=>xs.filter(x=>x.id!==p.id));this.loja.carregarProdutos();this.message.set('Produto excluído.');});}
 pedido(p:Pedido){this.acao(this.http.get<Pedido>('/api/pedidos/'+p.code),d=>{this.editPedido=d;});}
 adicionarItem(){this.editPedido?.lines.push({id:0,qty:1,product:{id:0,name:'',price:0}});}
 salvarPedido(){const p=this.editPedido;if(!p)return;
  const body={...p,items:p.lines.map(x=>({productId:Number(x.id),quantity:Number(x.qty)}))};
  this.acao(this.http.put('/api/pedidos/'+p.code,body),()=>{this.editPedido=null;this.loja.carregarProdutos();this.abrir('pedidos');});
 }
 excluirPedido(p:Pedido){if(!window.confirm('Excluir o pedido '+p.id+' e devolver seus itens ao estoque?'))return;
  this.acao(this.http.delete('/api/pedidos/'+p.code),()=>{this.pedidos.update(xs=>xs.filter(x=>x.code!==p.code));this.loja.carregarProdutos();this.message.set('Pedido excluído. Estoque devolvido.');});}
}
