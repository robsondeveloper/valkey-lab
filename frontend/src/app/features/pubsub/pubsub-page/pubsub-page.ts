import { DatePipe } from '@angular/common';
import {
  Component,
  DestroyRef,
  ElementRef,
  afterRenderEffect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormField, form, maxLength, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Canal, MensagemChat, Publicacao } from '../../../core/api/modelos';
import { TerminalStore } from '../../../core/terminal/terminal-store';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { Assinatura, EstadoAssinatura, PubsubApi } from '../pubsub-api';

interface MensagemNaTela extends MensagemChat {
  id: number;
}

@Component({
  selector: 'app-pubsub-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField, DatePipe],
  templateUrl: './pubsub-page.html',
  styleUrl: './pubsub-page.scss',
  host: { class: 'pagina', 'data-tipo': 'pubsub' },
})
export class PubsubPage {
  private readonly api = inject(PubsubApi);
  private readonly terminal = inject(TerminalStore);
  private readonly listaMensagens = viewChild<ElementRef<HTMLElement>>('lista');
  private assinatura: Assinatura | null = null;
  private sequencia = 0;

  protected readonly config = signal({
    canal: 'geral',
    autor: `aluno-${Math.floor(100 + Math.random() * 900)}`,
  });
  protected readonly configForm = form(this.config, (c) => {
    required(c.canal, { message: 'Informe o canal' });
    pattern(c.canal, /^[a-z0-9-]{1,30}$/, {
      message: 'Use só minúsculas, números e hífen (até 30)',
    });
    required(c.autor, { message: 'Informe seu nome' });
    maxLength(c.autor, 30, { message: 'Até 30 caracteres' });
  });

  protected readonly envio = signal({ texto: '' });
  protected readonly envioForm = form(this.envio, (e) => {
    required(e.texto, { message: 'Escreva a mensagem' });
    maxLength(e.texto, 280, { message: 'Até 280 caracteres' });
  });

  protected readonly estado = signal<EstadoAssinatura>('encerrado');
  protected readonly canalInscrito = signal<string | null>(null);
  protected readonly mensagens = signal<MensagemNaTela[]>([]);
  protected readonly ultimaPublicacao = signal<Publicacao | null>(null);
  protected readonly canais = signal<Canal[]>([]);
  protected readonly erro = signal<string | null>(null);

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'PUBLISH canal mensagem',
      complexidade: 'O(N+M)',
      descricao: 'Entrega a quem estiver inscrito agora; devolve quantos receberam.',
    },
    {
      comando: 'SUBSCRIBE canal',
      complexidade: 'O(N)',
      descricao: 'Passa a receber as mensagens do canal (N = canais assinados).',
    },
    { comando: 'UNSUBSCRIBE canal', complexidade: 'O(N)', descricao: 'Deixa de receber.' },
    {
      comando: 'PUBSUB CHANNELS padrão',
      complexidade: 'O(N)',
      descricao: 'Canais com pelo menos um inscrito.',
    },
    {
      comando: 'PUBSUB NUMSUB canal',
      complexidade: 'O(N)',
      descricao: 'Quantos inscritos cada canal tem.',
    },
  ];

  constructor() {
    this.inscrever();
    this.carregarCanais();
    inject(DestroyRef).onDestroy(() => this.assinatura?.encerrar());
    afterRenderEffect(() => {
      this.mensagens();
      const lista = this.listaMensagens()?.nativeElement;
      if (lista) lista.scrollTop = lista.scrollHeight;
    });
  }

  protected inscrever(): void {
    if (this.configForm.canal().invalid()) return;
    this.desinscrever(false);
    const canal = this.config().canal;
    this.canalInscrito.set(canal);
    this.mensagens.set([]);
    this.assinatura = this.api.assinar(
      canal,
      (mensagem) =>
        this.mensagens.update((lista) =>
          [...lista, { ...mensagem, id: ++this.sequencia }].slice(-100),
        ),
      (estado) => {
        this.estado.set(estado);
        if (estado === 'inscrito') this.carregarCanais();
      },
    );
    this.terminal.registrar({
      metodo: 'GET',
      url: `/v1/pubsub/canais/${canal}/mensagens`,
      status: null,
      comandos: [`SUBSCRIBE lab:chat:${canal}`],
      duracaoMs: null,
      erro: null,
      origem: 'sse',
    });
  }

  protected desinscrever(registrar = true): void {
    const canal = this.canalInscrito();
    if (!this.assinatura || !canal) return;
    this.assinatura.encerrar();
    this.assinatura = null;
    this.canalInscrito.set(null);
    if (registrar) {
      this.terminal.registrar({
        metodo: 'GET',
        url: `/v1/pubsub/canais/${canal}/mensagens (fechada)`,
        status: null,
        comandos: [`UNSUBSCRIBE lab:chat:${canal}`],
        duracaoMs: null,
        erro: null,
        origem: 'sse',
      });
      setTimeout(() => this.carregarCanais(), 300);
    }
  }

  protected publicar(evento: Event): void {
    evento.preventDefault();
    if (this.configForm().invalid()) return;
    submit(this.envioForm, async () => {
      const { canal, autor } = this.config();
      try {
        const r = await firstValueFrom(
          this.api.publicar(canal, autor.trim(), this.envio().texto.trim()),
        );
        this.ultimaPublicacao.set(r.dados);
        this.envio.set({ texto: '' });
        this.envioForm().reset();
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  protected carregarCanais(): void {
    this.api.canais().subscribe({
      next: (r) => this.canais.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected souEu(mensagem: MensagemChat): boolean {
    return mensagem.autor === this.config().autor.trim();
  }
}
