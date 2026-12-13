import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { InfoServidor } from '../../../core/api/modelos';
import { MODULOS } from '../../../core/modulos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarUptime } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { TipoTag } from '../../../shared/ui/tipo-tag/tipo-tag';
import { SistemaApi } from '../sistema-api';

@Component({
  selector: 'app-inicio-page',
  imports: [PaginaCabecalho, TabelaComandos, TipoTag, RouterLink, DecimalPipe],
  templateUrl: './inicio-page.html',
  styleUrl: './inicio-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sistema' },
})
export class InicioPage {
  private readonly api = inject(SistemaApi);

  protected readonly modulos = MODULOS;
  protected readonly info = signal<InfoServidor | null>(null);
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly confirmandoLimpeza = signal(false);
  protected readonly formatarUptime = formatarUptime;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'PING',
      complexidade: 'O(1)',
      descricao: 'Testa a conexão; o servidor responde PONG.',
    },
    {
      comando: 'INFO [seção]',
      complexidade: 'O(1)',
      descricao: 'Estatísticas do servidor: versão, memória, clientes, persistência.',
    },
    { comando: 'DBSIZE', complexidade: 'O(1)', descricao: 'Quantidade de chaves no banco atual.' },
    {
      comando: 'SCAN cursor MATCH p COUNT n',
      complexidade: 'O(1) por chamada',
      descricao: 'Percorre o keyspace aos poucos, sem travar o servidor.',
    },
    {
      comando: 'DEL chave [chave ...]',
      complexidade: 'O(N)',
      descricao: 'Remove chaves (N = número de chaves; coleções grandes custam mais).',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.info().subscribe({
      next: (r) => {
        this.info.set(r.dados);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected popular(): void {
    this.ocupado.set(true);
    this.aviso.set(null);
    this.api.popularExemplos().subscribe({
      next: (r) => {
        this.aviso.set(
          `${r.dados.chavesCriadas} chaves de exemplo criadas. Abra o Explorador para vê-las.`,
        );
        this.ocupado.set(false);
        this.carregar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected limpar(): void {
    if (!this.confirmandoLimpeza()) {
      this.confirmandoLimpeza.set(true);
      return;
    }
    this.confirmandoLimpeza.set(false);
    this.ocupado.set(true);
    this.aviso.set(null);
    this.api.limparLaboratorio().subscribe({
      next: (r) => {
        this.aviso.set(
          `${r.dados.chavesRemovidas} chaves lab:* removidas. O resto do banco não foi tocado.`,
        );
        this.ocupado.set(false);
        this.carregar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }
}
