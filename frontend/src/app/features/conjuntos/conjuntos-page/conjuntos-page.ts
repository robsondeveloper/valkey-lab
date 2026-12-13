import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import {
  Curso,
  MembroConjunto,
  OperacaoConjunto,
  TipoOperacaoConjunto,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { ConjuntosApi } from '../conjuntos-api';

const NOME_VALIDO = /^[a-z0-9-]{1,30}$/;
const MENSAGEM_NOME = 'Use só minúsculas, números e hífen (até 30)';

interface OpcaoOperacao {
  tipo: TipoOperacaoConjunto;
  rotulo: string;
  comando: string;
}

interface Regioes {
  a: string;
  b: string;
  soA: string[];
  ambos: string[];
  soB: string[];
}

@Component({
  selector: 'app-conjuntos-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField],
  templateUrl: './conjuntos-page.html',
  styleUrl: './conjuntos-page.scss',
  host: { class: 'pagina', 'data-tipo': 'set' },
})
export class ConjuntosPage {
  private readonly api = inject(ConjuntosApi);

  protected readonly cursos = signal<Curso[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly retorno = signal<(MembroConjunto & { acao: 'SADD' | 'SREM' }) | null>(null);

  protected readonly inscricao = signal({ curso: 'java', aluno: '' });
  protected readonly inscricaoForm = form(this.inscricao, (i) => {
    required(i.curso, { message: 'Informe o curso' });
    pattern(i.curso, NOME_VALIDO, { message: MENSAGEM_NOME });
    required(i.aluno, { message: 'Informe o aluno' });
    pattern(i.aluno, NOME_VALIDO, { message: MENSAGEM_NOME });
  });

  protected readonly opcoes: OpcaoOperacao[] = [
    { tipo: 'INTERSECAO', rotulo: 'Interseção', comando: 'SINTER' },
    { tipo: 'UNIAO', rotulo: 'União', comando: 'SUNION' },
    { tipo: 'DIFERENCA', rotulo: 'Diferença', comando: 'SDIFF' },
  ];
  /** Ordem de seleção importa: SDIFF A B ≠ SDIFF B A. */
  protected readonly selecionados = signal<string[]>([]);
  protected readonly tipo = signal<TipoOperacaoConjunto>('INTERSECAO');
  protected readonly operacao = signal<OperacaoConjunto | null>(null);

  /** Regiões do diagrama de Venn quando exatamente 2 cursos estão selecionados. */
  protected readonly regioes = computed<Regioes | null>(() => {
    const [a, b] = this.selecionados();
    if (this.selecionados().length !== 2) return null;
    const membros = (nome: string) =>
      new Set(this.cursos().find((c) => c.curso === nome)?.alunos ?? []);
    const conjuntoA = membros(a);
    const conjuntoB = membros(b);
    return {
      a,
      b,
      soA: [...conjuntoA].filter((x) => !conjuntoB.has(x)).sort(),
      ambos: [...conjuntoA].filter((x) => conjuntoB.has(x)).sort(),
      soB: [...conjuntoB].filter((x) => !conjuntoA.has(x)).sort(),
    };
  });

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'SADD chave membro',
      complexidade: 'O(1)',
      descricao: 'Adiciona; devolve 0 se o membro já existia (sem duplicatas).',
    },
    {
      comando: 'SREM chave membro',
      complexidade: 'O(1)',
      descricao: 'Remove; devolve 0 se não existia.',
    },
    {
      comando: 'SMEMBERS chave',
      complexidade: 'O(N)',
      descricao: 'Todos os membros, em ordem não garantida.',
    },
    { comando: 'SCARD chave', complexidade: 'O(1)', descricao: 'Quantidade de membros.' },
    {
      comando: 'SISMEMBER chave membro',
      complexidade: 'O(1)',
      descricao: 'Pertence ou não? Resposta instantânea.',
    },
    {
      comando: 'SINTER a b',
      complexidade: 'O(N·M)',
      descricao: 'Membros presentes em todos (N = menor conjunto, M = nº de conjuntos).',
    },
    {
      comando: 'SUNION a b',
      complexidade: 'O(N)',
      descricao: 'Membros de qualquer um (N = total de membros).',
    },
    {
      comando: 'SDIFF a b',
      complexidade: 'O(N)',
      descricao: 'Membros do primeiro que não estão nos demais.',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.cursos().subscribe({
      next: (r) => {
        this.cursos.set(r.dados);
        const existentes = new Set(r.dados.map((c) => c.curso));
        this.selecionados.update((lista) => lista.filter((c) => existentes.has(c)));
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected inscrever(evento: Event): void {
    evento.preventDefault();
    submit(this.inscricaoForm, async () => {
      const { curso, aluno } = this.inscricao();
      try {
        const r = await firstValueFrom(this.api.inscrever(curso, aluno));
        this.retorno.set({ ...r.dados, acao: 'SADD' });
        this.inscricao.update((v) => ({ ...v, aluno: '' }));
        this.inscricaoForm.aluno().reset();
        this.carregar();
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  protected desinscrever(curso: string, aluno: string): void {
    this.api.desinscrever(curso, aluno).subscribe({
      next: (r) => {
        this.retorno.set({ ...r.dados, acao: 'SREM' });
        this.carregar();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected alternarSelecao(curso: string, evento: Event): void {
    const marcado = (evento.target as HTMLInputElement).checked;
    this.selecionados.update((lista) =>
      marcado ? [...lista.filter((c) => c !== curso), curso] : lista.filter((c) => c !== curso),
    );
    this.operacao.set(null);
  }

  protected escolherTipo(tipo: TipoOperacaoConjunto): void {
    this.tipo.set(tipo);
    this.operacao.set(null);
  }

  protected calcular(): void {
    this.erro.set(null);
    this.api.operacao(this.tipo(), this.selecionados()).subscribe({
      next: (r) => this.operacao.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected letra(curso: string): string {
    const indice = this.selecionados().indexOf(curso);
    return indice < 0 ? '' : String.fromCharCode(65 + indice);
  }
}
