import { DatePipe } from '@angular/common';
import { Component, ElementRef, afterRenderEffect, inject, viewChild } from '@angular/core';
import { TerminalStore } from '../../core/terminal/terminal-store';
import { faixaLatencia, formatarDuracao, larguraLatencia } from '../../core/util/formatos';

/**
 * O "fio": cada chamada à API e os comandos exatos que ela enviou ao Valkey,
 * com a latência desenhada em escala logarítmica.
 */
@Component({
  selector: 'app-terminal-dock',
  imports: [DatePipe],
  templateUrl: './terminal-dock.html',
  styleUrl: './terminal-dock.scss',
})
export class TerminalDock {
  protected readonly terminal = inject(TerminalStore);
  private readonly log = viewChild<ElementRef<HTMLElement>>('log');

  protected readonly formatarDuracao = formatarDuracao;
  protected readonly larguraLatencia = larguraLatencia;
  protected readonly faixaLatencia = faixaLatencia;

  constructor() {
    // Sempre mostra a entrada mais recente (rolagem para o fim) quando chega algo novo.
    afterRenderEffect(() => {
      this.terminal.entradas();
      const elemento = this.log()?.nativeElement;
      if (elemento) {
        elemento.scrollTop = elemento.scrollHeight;
      }
    });
  }

  protected classeStatus(status: number | null): string {
    if (status === null) return 'status status--erro';
    if (status === 429) return 'status status--alerta';
    return status < 400 ? 'status status--ok' : 'status status--erro';
  }
}
