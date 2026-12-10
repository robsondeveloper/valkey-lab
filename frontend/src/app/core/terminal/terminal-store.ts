import { Service, computed, signal } from '@angular/core';

/** Uma linha do terminal: uma chamada HTTP e os comandos que ela disparou no Valkey. */
export interface EntradaTerminal {
  id: number;
  hora: Date;
  metodo: string;
  url: string;
  status: number | null;
  comandos: string[];
  duracaoMs: number | null;
  erro: string | null;
  /** 'sse' para assinaturas Pub/Sub abertas pelo navegador (EventSource). */
  origem: 'http' | 'sse';
}

const LIMITE_ENTRADAS = 200;

@Service()
export class TerminalStore {
  private sequencia = 0;
  private readonly _entradas = signal<EntradaTerminal[]>([]);

  readonly entradas = this._entradas.asReadonly();
  /** Aberto por padrão em telas largas; no celular começa recolhido para não cobrir a página. */
  readonly aberto = signal(
    typeof window === 'undefined' || window.matchMedia('(min-width: 900px)').matches,
  );
  readonly totalComandos = computed(() =>
    this._entradas().reduce((total, entrada) => total + entrada.comandos.length, 0),
  );

  registrar(entrada: Omit<EntradaTerminal, 'id' | 'hora'>): void {
    const nova: EntradaTerminal = { ...entrada, id: ++this.sequencia, hora: new Date() };
    this._entradas.update((lista) => [...lista, nova].slice(-LIMITE_ENTRADAS));
  }

  limpar(): void {
    this._entradas.set([]);
  }

  alternar(): void {
    this.aberto.update((valor) => !valor);
  }
}
