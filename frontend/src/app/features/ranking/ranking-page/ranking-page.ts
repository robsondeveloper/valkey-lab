import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit, validate } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { JogadorRanking, Ranking } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { RankingApi } from '../ranking-api';

const NOME_VALIDO = /^[a-z0-9-]{1,30}$/;
const MENSAGEM_NOME = 'Use só minúsculas, números e hífen (até 30)';

@Component({
  selector: 'app-ranking-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField, DecimalPipe],
  templateUrl: './ranking-page.html',
  styleUrl: './ranking-page.scss',
  host: { class: 'pagina', 'data-tipo': 'zset' },
})
export class RankingPage {
  private readonly api = inject(RankingApi);

  protected readonly opcoesTop = [5, 10, 20, 50];
  protected readonly top = signal(10);
  protected readonly ranking = signal<Ranking | null>(null);
  protected readonly destaque = signal<string | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly ultimaPontuacao = signal<JogadorRanking | null>(null);

  protected readonly pontuacao = signal({ jogador: '', pontos: 10 });
  protected readonly pontuacaoForm = form(this.pontuacao, (p) => {
    required(p.jogador, { message: 'Informe o jogador' });
    pattern(p.jogador, NOME_VALIDO, { message: MENSAGEM_NOME });
    validate(p.pontos, ({ value }) =>
      value() === 0 || !Number.isInteger(value())
        ? { kind: 'zero', message: 'Use um inteiro diferente de zero (pode ser negativo)' }
        : undefined,
    );
  });

  protected readonly busca = signal({ jogador: '' });
  protected readonly buscaForm = form(this.busca, (b) => {
    required(b.jogador, { message: 'Informe o jogador' });
    pattern(b.jogador, NOME_VALIDO, { message: MENSAGEM_NOME });
  });
  protected readonly encontrado = signal<JogadorRanking | null>(null);
  protected readonly naoEncontrado = signal<string | null>(null);

  protected readonly faixa = signal({ min: 0, max: 500 });
  protected readonly faixaForm = form(this.faixa, (f) => {
    validate(f.max, ({ value, valueOf }) =>
      value() < valueOf(f.min)
        ? { kind: 'ordem', message: 'O máximo deve ser ≥ mínimo' }
        : undefined,
    );
  });
  protected readonly resultadoFaixa = signal<JogadorRanking[] | null>(null);

  protected readonly maiorPontuacao = computed(() =>
    Math.max(1, ...(this.ranking()?.jogadores.map((j) => j.pontos) ?? [1])),
  );

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'ZINCRBY chave n membro',
      complexidade: 'O(log N)',
      descricao: 'Soma n ao score e reposiciona o membro na ordem.',
    },
    {
      comando: 'ZRANGE chave 0 9 REV WITHSCORES',
      complexidade: 'O(log N + M)',
      descricao: 'Top 10 do maior para o menor (forma moderna de ZREVRANGE).',
    },
    {
      comando: 'ZREVRANK chave membro',
      complexidade: 'O(log N)',
      descricao: 'Posição contando do maior score (0 = líder).',
    },
    { comando: 'ZSCORE chave membro', complexidade: 'O(1)', descricao: 'Score de um membro.' },
    { comando: 'ZCARD chave', complexidade: 'O(1)', descricao: 'Quantidade de membros.' },
    {
      comando: 'ZRANGE chave min max BYSCORE',
      complexidade: 'O(log N + M)',
      descricao: 'Membros com score dentro de uma faixa.',
    },
    { comando: 'ZREM chave membro', complexidade: 'O(log N)', descricao: 'Remove um membro.' },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.ranking(this.top()).subscribe({
      next: (r) => this.ranking.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected mudarTop(evento: Event): void {
    this.top.set(Number((evento.target as HTMLSelectElement).value));
    this.carregar();
  }

  protected pontuar(evento: Event): void {
    evento.preventDefault();
    submit(this.pontuacaoForm, async () => {
      const { jogador, pontos } = this.pontuacao();
      await this.somar(jogador, pontos);
      return undefined;
    });
  }

  protected async somar(jogador: string, pontos: number): Promise<void> {
    this.erro.set(null);
    try {
      const r = await firstValueFrom(this.api.pontuar(jogador, pontos));
      this.ultimaPontuacao.set(r.dados);
      this.destaque.set(jogador);
      this.carregar();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }

  protected remover(jogador: string): void {
    this.api.remover(jogador).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected buscar(evento: Event): void {
    evento.preventDefault();
    submit(this.buscaForm, async () => {
      this.encontrado.set(null);
      this.naoEncontrado.set(null);
      try {
        const r = await firstValueFrom(this.api.jogador(this.busca().jogador));
        this.encontrado.set(r.dados);
      } catch (e) {
        if (e instanceof HttpErrorResponse && e.status === 404) {
          this.naoEncontrado.set(
            `${this.busca().jogador} não está no ranking (ZSCORE devolveu nil).`,
          );
        } else {
          this.erro.set(mensagemDeErro(e));
        }
      }
      return undefined;
    });
  }

  protected buscarFaixa(evento: Event): void {
    evento.preventDefault();
    submit(this.faixaForm, async () => {
      try {
        const r = await firstValueFrom(this.api.faixa(this.faixa().min, this.faixa().max));
        this.resultadoFaixa.set(r.dados);
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }
}
