import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Carrinho, Produto } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarMoeda, formatarTtl } from '../../../core/util/formatos';
import { criarRelogio, ttlRestante } from '../../../core/util/relogio';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { HashesApi } from '../hashes-api';

@Component({
  selector: 'app-hashes-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField],
  templateUrl: './hashes-page.html',
  styleUrl: './hashes-page.scss',
  host: { class: 'pagina', 'data-tipo': 'hash' },
})
export class HashesPage {
  private readonly api = inject(HashesApi);
  private readonly agora = criarRelogio();

  protected readonly selecao = signal({ usuario: 'ana' });
  protected readonly selecaoForm = form(this.selecao, (s) => {
    required(s.usuario, { message: 'Informe o usuário' });
    pattern(s.usuario, /^[a-z0-9-]{1,30}$/, {
      message: 'Use só minúsculas, números e hífen (até 30)',
    });
  });

  protected readonly produtos = signal<Produto[]>([]);
  protected readonly carrinho = signal<Carrinho | null>(null);
  private readonly recebidoEm = signal(Date.now());
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly ttl = computed(() => {
    const c = this.carrinho();
    return c ? ttlRestante(c.ttlRestante, this.recebidoEm(), this.agora()) : -2;
  });

  /** Quantidade de cada produto no carrinho, para os botões do catálogo. */
  protected readonly quantidades = computed(() => {
    const mapa = new Map<string, number>();
    for (const item of this.carrinho()?.itens ?? []) {
      mapa.set(item.produtoId, item.quantidade);
    }
    return mapa;
  });

  protected readonly formatarMoeda = formatarMoeda;
  protected readonly formatarTtl = formatarTtl;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'HGETALL chave',
      complexidade: 'O(N)',
      descricao: 'Todos os campos e valores (N = número de campos).',
    },
    {
      comando: 'HINCRBY chave campo n',
      complexidade: 'O(1)',
      descricao: 'Soma n ao campo atomicamente; cria o campo se faltar.',
    },
    {
      comando: 'HDEL chave campo',
      complexidade: 'O(1)',
      descricao: 'Remove um campo. Sem campos, a chave deixa de existir.',
    },
    {
      comando: 'HSET chave campo valor',
      complexidade: 'O(1)',
      descricao: 'Grava um ou mais campos (não usado aqui, mas é o básico).',
    },
    {
      comando: 'EXPIRE chave 1800',
      complexidade: 'O(1)',
      descricao: 'Renova a validade do carrinho inteiro a cada alteração.',
    },
    {
      comando: 'DEL chave',
      complexidade: 'O(N)',
      descricao: 'Apaga o carrinho com todos os campos.',
    },
  ];

  constructor() {
    this.api.produtos().subscribe({
      next: (lista) => this.produtos.set(lista),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.abrir();
  }

  protected abrirCarrinho(evento: Event): void {
    evento.preventDefault();
    submit(this.selecaoForm, async () => {
      this.abrir();
      return undefined;
    });
  }

  private abrir(usuario = this.selecao().usuario): void {
    this.executar(() => firstValueFrom(this.api.carrinho(usuario)));
  }

  protected alterar(produtoId: string, quantidade: number): void {
    this.executar(() =>
      firstValueFrom(this.api.alterarQuantidade(this.usuario(), produtoId, quantidade)),
    );
  }

  protected remover(produtoId: string): void {
    this.executar(() => firstValueFrom(this.api.removerItem(this.usuario(), produtoId)));
  }

  protected esvaziar(): void {
    this.ocupado.set(true);
    this.api.esvaziar(this.usuario()).subscribe({
      next: () => {
        this.ocupado.set(false);
        this.abrir(this.usuario());
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  /** As ações valem para o carrinho aberto; trocar de usuário exige "Abrir carrinho". */
  private usuario(): string {
    return this.carrinho()?.usuario ?? this.selecao().usuario;
  }

  private async executar(chamada: () => Promise<{ dados: Carrinho }>): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    try {
      const r = await chamada();
      this.carrinho.set(r.dados);
      this.recebidoEm.set(Date.now());
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }
}
